package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmApplyFormParseApplyBo;
import org.dromara.rpm.domain.vo.RpmApplyFormAccuracyStatsVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseTaskVo;

import java.util.List;

/**
 * 申报表解析异步任务服务（方案 A 主入口）。
 * <p>提交—查询—取消三段式，配合前端轮询实现 OCR 异步化。
 */
public interface IRpmApplyFormParseTaskService {

    /**
     * 提交解析任务。
     * <p>幂等：同 project+oss 已有 PENDING/RUNNING 任务时抛 409「已有解析任务进行中」。
     * <p>结果缓存命中时直接落 SUCCESS + 写 result_vo_json，跳过执行。
     *
     * @param projectId 项目 ID
     * @param ossId     申报表附件 OSS ID
     * @return 任务 VO（含 taskId 与初始 status）
     */
    RpmApplyFormParseTaskVo submitTask(Long projectId, Long ossId);

    /**
     * 查询任务状态。
     *
     * @param taskId 任务 ID
     * @return 任务 VO（含 stage/progress/resultVo/failMsg）
     */
    RpmApplyFormParseTaskVo queryTask(Long taskId);

    /**
     * 取消任务。
     * <p>PENDING 立即标 CANCELED；RUNNING 标 CANCELED（执行器在下个检查点退出）。
     *
     * @param taskId 任务 ID
     */
    void cancelTask(Long taskId);

    /**
     * 查询项目的活跃任务（PENDING/RUNNING），用于前端重新进入页面时恢复进度。
     *
     * @param projectId 项目 ID
     * @param ossId     申报表附件 OSS ID（可空，空则查该项目下所有活跃任务）
     * @return 活跃任务列表
     */
    List<RpmApplyFormParseTaskVo> listActiveTasks(Long projectId, Long ossId);

    /**
     * 记录申报表识别结果回填（解析来源标记，供准确率统计）。
     */
    void recordApplied(RpmApplyFormParseApplyBo bo);

    /**
     * 识别准确率：未修订字段 / 已回填字段。
     */
    RpmApplyFormAccuracyStatsVo accuracyStats(Long projectId);
}
