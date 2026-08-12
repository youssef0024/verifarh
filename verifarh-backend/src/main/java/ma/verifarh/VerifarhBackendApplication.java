package ma.verifarh;

import ma.verifarh.config.DocumentsProperties;
import ma.verifarh.config.FastApiProperties;
import ma.verifarh.config.JwtProperties;
import ma.verifarh.config.MailProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Point d'entree de l'application.
 *
 * @EnableAsync  : necessaire pour que @Async sur FastApiClientImpl.lancerTraitement
 *                 s'execute vraiment sur un thread separe (sans cette annotation,
 *                 @Async est silencieusement ignoree - piege classique).
 * @EnableRetry  : necessaire pour que @Retryable fonctionne sur les appels HTTP
 *                 vers FastAPI (resilience en cas d'indisponibilite temporaire).
 */
@SpringBootApplication
@EnableAsync
@EnableRetry
@EnableConfigurationProperties({JwtProperties.class, FastApiProperties.class, DocumentsProperties.class, MailProperties.class})
public class VerifarhBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(VerifarhBackendApplication.class, args);
    }
}
