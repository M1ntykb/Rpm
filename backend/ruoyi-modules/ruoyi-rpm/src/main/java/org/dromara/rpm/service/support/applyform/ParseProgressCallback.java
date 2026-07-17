package org.dromara.rpm.service.support.applyform;

/**
 * 申报表异步解析进度回调。
 * <p>由异步执行器实现，核心解析逻辑在每阶段完成后调用 {@link #update(String, int)} 回写任务表的 stage/progress。
 * <p>stage 取值：DOWNLOAD / EXTRACT_TEXT / OCR_FULL / OCR_MEMBER / PARSE_TEMPLATE / DONE；
 * progress 0-100。实现可在其中检查任务是否被取消，若已取消则抛出
 * {@link ParseTaskCanceledException} 中断后续阶段（运行时异常，避免污染核心解析方法签名）。
 */
@FunctionalInterface
public interface ParseProgressCallback {

    /**
     * @param stage    当前阶段
     * @param progress 0-100
     */
    void update(String stage, int progress);
}
