package dev.lab.api.link.code;


import dev.lab.api.link.Link;
import dev.lab.api.link.repositories.LinkRepository;
import dev.lab.api.link.utils.Constants;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;
import java.util.UUID;

public class HashCodeGenerator implements CodeGenerator {

    private static final int MAX_ATTEMPTS = 3;

    private final LinkRepository repository;

    public HashCodeGenerator(LinkRepository repository) {
        this.repository = repository;
    }

    @Override
    public String generateCode(String url) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            var input = attempt == 0
                    ? url
                    : url + ":" + UUID.randomUUID();
            String code = hashUrl(input);

            Optional<Link> found = repository.findByCode(code);

            if (found.isEmpty()) {
                return code;
            }
        }
        throw new IllegalStateException("No free code after " + MAX_ATTEMPTS + " attempts");
    }

    private String hashUrl(String url) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] hash = sha256.digest(url.getBytes(StandardCharsets.UTF_8));
            long hashPrefix = ByteBuffer.wrap(hash).getLong();
            long codeNumber = Math.floorMod(hashPrefix, CodeShuffler.M);
            return Base62.encodePadded(codeNumber, Constants.CODE_REQUIRED_LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Failed to generate code", e);
        }
    }
}
