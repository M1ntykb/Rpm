package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmApplyFormParseBo;
import org.dromara.rpm.domain.bo.RpmApplyFormParseApplyBo;
import org.dromara.rpm.domain.vo.RpmApplyFormAccuracyStatsVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseTaskVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.service.IRpmApplyFormParseTaskService;
import org.dromara.rpm.service.IRpmProjectApplyFormParseService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 科研项目申报表 · 附件智能识别（docx / pdf）
 * <p>同步入口 {@code /parse/{projectId}} 作 fallback（灰度开关 {@code rpm.apply-form.async-enabled} 默认 false）；
 * 异步入口 {@code /parseTask} 为主方案（A），提交—查询—取消三段式。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/applyForm")
public class RpmProjectApplyFormController extends BaseController {

    private final IRpmProjectApplyFormParseService applyFormParseService;
    private final IRpmApplyFormParseTaskService applyFormParseTaskService;

    @SaCheckPermission(value = {"rpm:project:edit", "rpm:projectArchive:edit", "rpm:projectArchive:supplement"}, mode = SaMode.OR)
    @Log(title = "申报表附件识别", businessType = BusinessType.OTHER)
    @PostMapping("/parse/{projectId}")
    public R<RpmApplyFormParseVo> parseFromAttachment(
        @NotNull(message = "项目ID不能为空") @PathVariable Long projectId,
        @Valid @RequestBody RpmApplyFormParseBo bo) {
        return R.ok(applyFormParseService.parseFromOss(projectId, bo));
    }

    /**
     * 提交异步解析任务（方案 A）。
     */
    @SaCheckPermission(value = {"rpm:project:edit", "rpm:projectArchive:edit", "rpm:projectArchive:supplement"}, mode = SaMode.OR)
    @Log(title = "申报表异步解析-提交", businessType = BusinessType.OTHER)
    @PostMapping("/parseTask")
    public R<RpmApplyFormParseTaskVo> submitParseTask(
        @NotNull(message = "项目ID不能为空") @RequestParam Long projectId,
        @NotNull(message = "ossId不能为空") @RequestParam Long ossId) {
        return R.ok(applyFormParseTaskService.submitTask(projectId, ossId));
    }

    /**
     * 查询异步解析任务状态（前端 2s 轮询）。
     */
    @SaCheckPermission(value = {"rpm:project:list", "rpm:projectArchive:list"}, mode = SaMode.OR)
    @GetMapping("/parseTask/{taskId}")
    public R<RpmApplyFormParseTaskVo> queryParseTask(
        @NotNull(message = "taskId不能为空") @PathVariable Long taskId) {
        return R.ok(applyFormParseTaskService.queryTask(taskId));
    }

    /**
     * 取消异步解析任务。
     */
    @SaCheckPermission(value = {"rpm:project:edit", "rpm:projectArchive:edit", "rpm:projectArchive:supplement"}, mode = SaMode.OR)
    @Log(title = "申报表异步解析-取消", businessType = BusinessType.OTHER)
    @DeleteMapping("/parseTask/{taskId}")
    public R<Void> cancelParseTask(
        @NotNull(message = "taskId不能为空") @PathVariable Long taskId) {
        applyFormParseTaskService.cancelTask(taskId);
        return R.ok();
    }

    /**
     * 查询项目的活跃解析任务（前端重新进入页面时恢复进度）。
     */
    @SaCheckPermission(value = {"rpm:project:list", "rpm:projectArchive:list"}, mode = SaMode.OR)
    @GetMapping("/parseTask/active")
    public R<List<RpmApplyFormParseTaskVo>> listActiveParseTasks(
        @NotNull(message = "项目ID不能为空") @RequestParam Long projectId,
        @RequestParam(required = false) Long ossId) {
        return R.ok(applyFormParseTaskService.listActiveTasks(projectId, ossId));
    }

    /**
     * 记录申报表识别回填（解析来源标记，业务优化 5.9）。
     */
    @SaCheckPermission(value = {"rpm:project:edit", "rpm:projectArchive:edit", "rpm:projectArchive:supplement"}, mode = SaMode.OR)
    @Log(title = "申报表识别回填留痕", businessType = BusinessType.UPDATE)
    @PostMapping("/recordApply")
    public R<Void> recordApply(@Valid @RequestBody RpmApplyFormParseApplyBo bo) {
        applyFormParseTaskService.recordApplied(bo);
        return R.ok();
    }

    /**
     * 申报表识别准确率（未修订字段 / 已回填字段）。
     */
    @SaCheckPermission(value = {"rpm:project:list", "rpm:projectArchive:list"}, mode = SaMode.OR)
    @GetMapping("/accuracyStats")
    public R<RpmApplyFormAccuracyStatsVo> accuracyStats(
        @NotNull(message = "项目ID不能为空") @RequestParam Long projectId) {
        return R.ok(applyFormParseTaskService.accuracyStats(projectId));
    }
}
