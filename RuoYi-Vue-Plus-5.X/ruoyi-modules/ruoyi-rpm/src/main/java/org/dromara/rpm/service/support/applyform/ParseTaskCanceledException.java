package org.dromara.rpm.service.support.applyform;

/**
 * 异步解析任务被取消时抛出（运行时异常）。
 * <p>执行器在 {@link ParseProgressCallback#update} 中检测到任务状态变为 CANCELED 时抛出，
 * 核心解析逻辑无需声明 checked exception；执行器捕获后标记任务为 CANCELED 并记录 finished_time。
 */
public class ParseTaskCanceledException extends RuntimeException {

    public ParseTaskCanceledException() {
        super("申报表解析任务已取消");
    }

    public ParseTaskCanceledException(String message) {
        super(message);
    }
}
