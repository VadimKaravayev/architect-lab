package dev.lab.api.link.services;

import dev.lab.api.link.DeleteResult;
import dev.lab.api.link.Link;
import dev.lab.api.link.code.CodeGenerator;
import dev.lab.api.link.exceptions.InvalidUrlException;
import dev.lab.api.link.exceptions.LinkGoneException;
import dev.lab.api.link.exceptions.LinkNotFoundException;
import dev.lab.api.link.repositories.LinkRepository;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.Optional;

@Service
public class LinkService {

    private final LinkRepository linkRepository;
    private final CodeGenerator codeGenerator;

    public LinkService(LinkRepository linkRepository, CodeGenerator codeGenerator) {
        this.linkRepository = linkRepository;
        this.codeGenerator = codeGenerator;
    }

    public Link create(CreateLinkCommand command) {
        String url = command.url();
        validateUrl(url);
        Instant expiresAt = command.expiresAt();
        String code = codeGenerator.generateCode(url);

        return linkRepository.insert(code, url, expiresAt);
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
        Optional<Link> maybeLink = linkRepository.findByCode(code);
        Link link = maybeLink.orElseThrow(() -> new LinkNotFoundException("Link not found"));
        boolean isDeleted = link.deletedAt() != null;
        if (isExpired(link) || isDeleted) {
            throw new LinkGoneException("Link is gone");
        }
        return link.longUrl();
    }

    private static boolean isExpired(Link link) {
        return link.expiresAt() != null && link.expiresAt().isBefore(Instant.now());
    }

    public void delete(String code) {
        DeleteResult deleteResult = linkRepository.markDeleted(code);
        if (DeleteResult.NOT_FOUND == deleteResult) {
            throw new LinkNotFoundException("Link, code: " + code + ", not found");
        }
    }
}
