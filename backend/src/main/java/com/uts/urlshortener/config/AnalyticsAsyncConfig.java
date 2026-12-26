package com.uts.urlshortener.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configures a bounded executor dedicated to best-effort asynchronous click-event persistence.
 *
 * <p>Note: Because this executor uses an in-memory bounded queue, it does NOT guarantee
 * delivery during sudden crashes or sustained saturation. Production deployments requiring
 * durable analytics should swap {@code AsyncClickEventProcessor} for a transactional outbox
 * or durable message broker (e.g., Kafka or RabbitMQ).</p>
 */
@Configuration
public class AnalyticsAsyncConfig {

    @Bean(name = "clickEventExecutor")
    public Executor clickEventExecutor(AnalyticsProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getCorePoolSize());
        executor.setMaxPoolSize(Math.max(properties.getCorePoolSize(), properties.getMaxPoolSize()));
        executor.setQueueCapacity(properties.getQueueCapacity());
        executor.setThreadNamePrefix("click-analytics-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        // Explicitly abort on full queue so AsyncClickEventProcessor can count and log drops without blocking redirects.
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.AbortPolicy());
        executor.initialize();
        return executor;
    }
}
