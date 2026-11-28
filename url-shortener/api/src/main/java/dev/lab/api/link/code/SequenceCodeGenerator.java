package dev.lab.api.link.code;

import dev.lab.api.link.repositories.LinkRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.code-strategy", havingValue = "sequence", matchIfMissing = true)
public class SequenceCodeGenerator implements CodeGenerator {

    private final LinkRepository repository;

    public SequenceCodeGenerator(LinkRepository repository) {
        this.repository = repository;
    }

    @Override
    public String generateCode(String url) {
        return Base62.encode(repository.nextId());
    }
}
