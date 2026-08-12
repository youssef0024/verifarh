package ma.verifarh.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Deux pools de threads NOMMES et SEPARES, plutot qu'un seul pool @Async
 * implicite partage :
 *
 * - traitementExecutor : appels au microservice OCR/NLP (FastApiClientImpl).
 *   Ces appels sont lents (jusqu'a ~20s) et retry-ables (@Retryable).
 * - emailExecutor : envoi des emails (notification de decision, code de
 *   reinitialisation). Un SMTP lent ou injoignable ne doit JAMAIS retarder
 *   ou saturer le pool qui traite les candidatures - c'est precisement ce
 *   que cette isolation garantit : meme si tous les threads d'emailExecutor
 *   sont bloques sur un SMTP en timeout, traitementExecutor continue de
 *   tourner normalement, et inversement.
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "traitementExecutor")
    public TaskExecutor traitementExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("traitement-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "emailExecutor")
    public TaskExecutor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("email-");
        executor.initialize();
        return executor;
    }
}
