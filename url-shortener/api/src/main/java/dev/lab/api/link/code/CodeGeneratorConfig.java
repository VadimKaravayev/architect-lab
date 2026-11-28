package dev.lab.api.link.code;

import dev.lab.api.link.repositories.LinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CodeGeneratorConfig {

    @Bean
    public CodeGenerator codeGenerator(@Value("${app.code-strategy:sequence}") CodeStrategy strategy,
                                       LinkRepository linkRepository) {

        return switch (strategy) {
            case SEQUENCE -> new SequenceCodeGenerator(linkRepository);
            case RANGE -> new RangeCodeGenerator(linkRepository);
            case HASH -> new HashCodeGenerator(linkRepository);
        };

    }
}
