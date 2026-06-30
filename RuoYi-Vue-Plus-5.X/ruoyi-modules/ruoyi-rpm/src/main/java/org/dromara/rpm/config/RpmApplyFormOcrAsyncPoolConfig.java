package org.dromara.rpm.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 申报表 OCR 异步线程池（{@code ocrAsyncPool}）。
 * <p>核心 2 / 最大 4 / 队列 10；线程名前缀 {@code ocr-async-} 便于日志识别与故障隔离。
 * <p>拒绝策略 {@code AbortPolicy}：队列满时抛 {@link java.util.concurrent.RejectedExecutionException}，
 * 由调用方（submitTask）兜底——当前实现是提交后已落表 PENDING，提交失败时需捕获并标 FAILED；
 * 若希望「主线程同步降级执行」可改 {@code CallerRunsPolicy}，但会重新占用 HTTP 线程，与本异步化目标相悖，故不采用。
 */
@Slf4j
@Configuration
public class RpmApplyFormOcrAsyncPoolConfig {

    @Value("${rpm.apply-form.ocr-async.pool.core:2}")
    private int corePoolSize;

    @Value("${rpm.apply-form.ocr-async.pool.max:4}")
    private int maxPoolSize;

    @Value("${rpm.apply-form.ocr-async.pool.queue:10}")
    private int queueCapacity;

    @Bean("ocrAsyncPool")
    public ThreadPoolTaskExecutor ocrAsyncPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("ocr-async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        log.info("ocrAsyncPool initialized core={} max={} queue={} rejections=AbortPolicy",
            corePoolSize, maxPoolSize, queueCapacity);
        return executor;
    }
}
