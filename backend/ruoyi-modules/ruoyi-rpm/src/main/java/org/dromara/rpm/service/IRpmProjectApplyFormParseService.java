package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmApplyFormParseBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.service.support.applyform.ParseProgressCallback;

/**
 * 科研项目申报表附件识别
 */
public interface IRpmProjectApplyFormParseService {

    /**
     * 从 OSS 上的 docx 申报表识别字段（当前支持华北有色 docx 样表）。
     * <p>同步入口（fallback）：受 {@code Semaphore(2)} 限流，灰度开关关闭或异步不可用时使用。
     */
    RpmApplyFormParseVo parseFromOss(Long projectId, RpmApplyFormParseBo bo);

    /**
     * 异步执行器调用的核心解析入口（不含权限校验与同步限流——提交时已校验，并发由异步线程池约束）。
     * <p>调用方需自行处于正确的租户上下文中（{@link org.dromara.common.tenant.helper.TenantHelper#dynamic}）。
     *
     * @param projectId 项目 ID
     * @param ossId     申报表附件 OSS ID
     * @param callback  进度回调，每个阶段完成时回写 stage/progress；实现可在其中检查取消标志
     * @return 解析结果 VO（成功时序列化为 JSON 写入任务表）
     */
    RpmApplyFormParseVo doParseForAsync(Long projectId, Long ossId, ParseProgressCallback callback);

    /**
     * 异步执行器：仅下载 OSS 字节（供执行器计算 MD5 + 缓存命中判断后再决定是否调用 doParseWithBytes）。
     * <p>不含项目/权限/大小校验（已在 submitTask 完成）。
     */
    byte[] downloadOssBytesForAsync(Long ossId);

    /**
     * 异步执行器：基于已下载的字节执行解析（避免执行器下载后又因缓存未命中在 doParse 内重复下载）。
     * <p>含项目加载与附件归属提示，不含权限/大小校验（已在 submitTask 完成）。
     */
    RpmApplyFormParseVo doParseWithBytes(Long projectId, Long ossId, byte[] bytes, ParseProgressCallback callback);
}
