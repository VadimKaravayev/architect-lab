package dev.lab.api.link.services;

import dev.lab.api.link.DeleteResult;
import dev.lab.api.link.Link;
import dev.lab.api.link.cache.LinkCache;
import dev.lab.api.link.code.CodeGenerator;
import dev.lab.api.link.exceptions.InvalidUrlException;
import dev.lab.api.link.exceptions.LinkGoneException;
import dev.lab.api.link.exceptions.LinkNotFoundException;
import dev.lab.api.link.repositories.LinkRepository;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class LinkService {

    public static final int DEFAULT_CACHE_TTL_HRS = 24;
    private final LinkRepository linkRepository;
    private final CodeGenerator codeGenerator;
    private final LinkCache linkCache;

    public LinkService(LinkRepository linkRepository, CodeGenerator codeGenerator, LinkCache linkCache) {
        this.linkRepository = linkRepository;
        this.codeGenerator = codeGenerator;
        this.linkCache = linkCache;
    }

    public Link create(CreateLinkCommand command) {
        String url = command.url();
        validateUrl(url);
        Instant expiresAt = command.expiresAt();
        String code = codeGenerator.generateCode(url);
        Link newLink = linkRepository.insert(code, url, expiresAt);
        linkCache.evict(code);
        return newLink;
    }

    private static void validateUrl(String url) {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new InvalidUrlException(e.getMessage());
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || !scheme.equalsIgnoreCase("http")
                && !scheme.equalsIgnoreCase("https")) {
            throw new InvalidUrlException("Url must have http or https");
        }

        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new InvalidUrlException("Host is empty");
        }
    }

    public String resolve(String code) {
        Optional<String> cached = linkCache.get(code);
        if (cached.isPresent()) {
            var cachedLink = cached.get();
            if (linkCache.isMarkedNotFound(cachedLink)) {
                throw new LinkNotFoundException("Link not found for code: " + code);
            }
            return cachedLink;
        }
        Optional<Link> maybeLink = linkRepository.findByCode(code);
        Link link = maybeLink.orElseThrow(() -> {
            linkCache.putNotFound(code);
            return new LinkNotFoundException("Link not found for code: " + code);
        });
        boolean isDeleted = link.deletedAt() != null;
        if (isExpired(link) || isDeleted) {
            throw new LinkGoneException("Link is gone");
        }
        String longUrl = link.longUrl();
        linkCache.put(code, longUrl, computeCacheTtl(link));
        return longUrl;
    }

    private static boolean isExpired(Link link) {
        return link.expiresAt() != null && link.expiresAt().isBefore(Instant.now());
    }

    private static Duration computeCacheTtl(Link link) {
        Instant expiresAt = link.expiresAt();
        Duration defaultTtl = Duration.ofHours(DEFAULT_CACHE_TTL_HRS);
        if (expiresAt == null) {
            return defaultTtl;
        }
        Duration remainedUntilExpiry = Duration.between(Instant.now(), expiresAt);

        return Collections.min(List.of(defaultTtl, remainedUntilExpiry));
    }

    public void delete(String code) {
        DeleteResult deleteResult = linkRepository.markDeleted(code);
        if (DeleteResult.NOT_FOUND == deleteResult) {
            throw new LinkNotFoundException("Link, code: " + code + ", not found");
        }
        linkCache.evict(code);
    }
}
