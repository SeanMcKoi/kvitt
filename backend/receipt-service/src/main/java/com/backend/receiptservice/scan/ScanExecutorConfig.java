package com.backend.receiptservice.scan;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Local thread pool for receipt scans, used only without the kafka profile (with Kafka, scans
 * are dispatched through the receipt-scan-requests topic to ScanRequestListener). Scans that
 * don't fit in the queue stay QUEUED and are requested again by the recovery sweep.
 */
@Configuration
@Profile("!kafka")
public class ScanExecutorConfig {

    @Bean
    public ThreadPoolTaskExecutor scanExecutor(
            @Value("${kvitt.scan.threads:2}") int threads,
            @Value("${kvitt.scan.queue-capacity:50}") int queueCapacity
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("receipt-scan-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }
}
