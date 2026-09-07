package org.dromara.rpm.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * Outbox after-commit 异步起流线程池（{@code workflowOutboxAsyncPool}）。
 * <p>拒绝策略 AbortPolicy：队列满时丢给定时扫描兜底，避免占用 HTTP 线程同步起流。
 */
@Slf4j
@Configuration
public class RpmWorkflowOutboxAsyncPoolConfig {

    @Bean("workflowOutboxAsyncPool")
    public ThreadPoolTaskExecutor workflowOutboxAsyncPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("wf-outbox-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("workflowOutboxAsyncPool initialized core=2 max=8 queue=200 rejections=AbortPolicy");
        return executor;
    }
}
