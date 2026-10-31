package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectCreateBo;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateBo;
import org.dromara.rpm.domain.bo.RpmProjectUpdateBo;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;
import org.dromara.rpm.domain.vo.RpmProjectLifecycleNodeVo;
import org.dromara.rpm.domain.vo.RpmProjectManageOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.service.IRpmProjectLifecycleService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTerminateService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 科研项目申报
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project")
public class RpmProjectController extends BaseController {

    private final IRpmProjectService rpmProjectService;
    private final IRpmProjectTerminateService terminateService;
    private final IRpmProjectLifecycleService lifecycleService;

    @SaCheckPermission("rpm:project:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectVo> list(@Validated(QueryGroup.class) RpmProjectQueryBo bo, PageQuery pageQuery) {
        if (bo.getExcludeHistoricalDraft() == null) {
            bo.setExcludeHistoricalDraft(true);
        }
        return rpmProjectService.queryPageList(bo, pageQuery);
    }

    /**
     * 导出项目申报列表（与列表相同的查询条件；超过上限请缩小筛选）
     */
    @SaCheckPermission("rpm:project:export")
    @Log(title = "科研项目申报", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(@Validated(QueryGroup.class) RpmProjectQueryBo bo, HttpServletResponse response) {
        rpmProjectService.exportProjectList(bo, response);
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{projectId}")
    public R<RpmProjectVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long projectId) {
        return R.ok(rpmProjectService.queryById(projectId));
    }

    /**
     * 项目生命周期时间轴（业务优化 5.3）：申报 → 立项 → 在研 → 结题验收 → 完结 → 归档。
     */
    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{projectId}/lifecycle")
    public R<List<RpmProjectLifecycleNodeVo>> lifecycle(@NotNull(message = "主键不能为空") @PathVariable Long projectId) {
        return R.ok(lifecycleService.listLifecycleNodes(projectId));
    }

    @SaCheckPermission("rpm:project:add")
    @Log(title = "科研项目申报", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Long> add(@Validated(AddGroup.class) @RequestBody RpmProjectCreateBo bo) {
        boolean ok = rpmProjectService.insertByBo(bo);
        return ok ? R.ok(bo.getProjectId()) : R.fail();
    }

    @SaCheckPermission("rpm:project:edit")
    @Log(title = "科研项目申报", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectUpdateBo bo) {
        return toAjax(rpmProjectService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:project:remove")
    @Log(title = "科研项目申报", businessType = BusinessType.DELETE)
    @DeleteMapping("/{projectIds}")
    public R<Void> remove(@PathVariable Long[] projectIds) {
        return toAjax(rpmProjectService.deleteWithValidByIds(Arrays.asList(projectIds), true));
    }

    @SaCheckPermission("rpm:project:submitPre")
    @Log(title = "提交预申报", businessType = BusinessType.UPDATE)
    @PutMapping("/submit/pre/{projectId}")
    public R<Void> submitPre(@PathVariable Long projectId) {
        return toAjax(rpmProjectService.submitPreApply(projectId));
    }

    @SaCheckPermission("rpm:project:submitFormal")
    @Log(title = "提交正式申报", businessType = BusinessType.UPDATE)
    @PutMapping("/submit/formal/{projectId}")
    public R<Void> submitFormal(@PathVariable Long projectId) {
        return toAjax(rpmProjectService.submitFormalApply(projectId));
    }

    @SaCheckPermission("rpm:project:submitClosure")
    @Log(title = "在研项目结题申请", businessType = BusinessType.UPDATE)
    @PutMapping("/submit/complete/{projectId}")
    public R<Void> submitComplete(@PathVariable Long projectId) {
        return toAjax(rpmProjectService.submitComplete(projectId));
    }

    /**
     * 正常 SYSTEM 项目确认归档（COMPLETED → ARCHIVED）。仅科研管理员/超管；权限码复用 rpm:projectArchive:confirm。
     */
    @SaCheckPermission("rpm:projectArchive:confirm")
    @Log(title = "正常项目确认归档", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PutMapping("/archive/{projectId}")
    public R<Void> confirmSystemArchive(@NotNull(message = "主键不能为空") @PathVariable Long projectId) {
        return toAjax(rpmProjectService.confirmSystemArchive(projectId));
    }

    @SaCheckPermission("rpm:project:submitTerminate")
    @Log(title = "在研项目终止申请", businessType = BusinessType.INSERT)
    @PutMapping("/submit/terminate/{projectId}")
    public R<Void> submitTerminate(@PathVariable Long projectId,
                                   @RequestBody(required = false) RpmProjectTerminateBo bo) {
        RpmProjectTerminateBo req = new RpmProjectTerminateBo();
        req.setProjectId(projectId);
        if (bo != null) {
            req.setApplyReason(bo.getApplyReason());
        }
        return toAjax(terminateService.submitByBo(req));
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/ensure/inProgress/{projectId}")
    public R<Void> ensureInProgress(@PathVariable Long projectId) {
        rpmProjectService.ensureInProgress(projectId);
        return R.ok();
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/dashboard/summary")
    public R<RpmDashboardSummaryVo> dashboardSummary() {
        return R.ok(rpmProjectService.getDashboardSummary());
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/dashboard/todos")
    public R<List<RpmDashboardTodoVo>> dashboardTodos() {
        return R.ok(rpmProjectService.getDashboardTodos());
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/dashboard/trends")
    public R<List<RpmDashboardTrendVo>> dashboardTrends(@RequestParam(required = false, defaultValue = "12") Integer months) {
        return R.ok(rpmProjectService.getDashboardTrends(months));
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/manage/overview/{projectId}")
    public R<RpmProjectManageOverviewVo> manageOverview(@PathVariable Long projectId) {
        return R.ok(rpmProjectService.getManageOverview(projectId));
    }

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/manage/overview/batch")
    public R<Map<Long, RpmProjectManageOverviewVo>> manageOverviewBatch(
        @RequestParam("projectIds") @Size(max = 100, message = "批量概览一次最多 100 个项目") List<Long> projectIds) {
        return R.ok(rpmProjectService.getManageOverviewBatch(projectIds));
    }

    /**
     * 过程记录时间线：projectId 为空时为权限内在研模块可读范围跨项目聚合（默认最多 300 条，可用 maxRows 调整）。
     */
    @SaCheckPermission("rpm:processRecord:query")
    @GetMapping("/processTrace/list")
    public R<List<RpmProjectProcessTraceVo>> listProcessTraceByQuery(
        @RequestParam(value = "projectId", required = false) Long projectId,
        @RequestParam(value = "changeType", required = false) String changeType,
        @RequestParam(value = "traceType", required = false) String traceType,
        @RequestParam(value = "operatorUserId", required = false) Long operatorUserId,
        @RequestParam(value = "operateTimeBegin", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeBegin,
        @RequestParam(value = "operateTimeEnd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeEnd,
        @RequestParam(value = "maxRows", required = false) Integer maxRows) {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setChangeType(changeType);
        bo.setTraceType(traceType);
        bo.setOperatorUserId(operatorUserId);
        bo.setOperateTimeBegin(operateTimeBegin);
        bo.setOperateTimeEnd(operateTimeEnd);
        if (maxRows == null && projectId == null) {
            bo.setMaxRows(300);
        } else {
            bo.setMaxRows(maxRows);
        }
        return R.ok(rpmProjectService.listProcessTrace(bo));
    }

    @SaCheckPermission("rpm:processRecord:query")
    @GetMapping("/{projectId}/processTrace/list")
    public R<List<RpmProjectProcessTraceVo>> listProcessTrace(
        @NotNull(message = "主键不能为空") @PathVariable Long projectId,
        @RequestParam(value = "changeType", required = false) String changeType,
        @RequestParam(value = "traceType", required = false) String traceType,
        @RequestParam(value = "operatorUserId", required = false) Long operatorUserId,
        @RequestParam(value = "operateTimeBegin", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeBegin,
        @RequestParam(value = "operateTimeEnd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeEnd,
        @RequestParam(value = "maxRows", required = false) Integer maxRows) {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setChangeType(changeType);
        bo.setTraceType(traceType);
        bo.setOperatorUserId(operatorUserId);
        bo.setOperateTimeBegin(operateTimeBegin);
        bo.setOperateTimeEnd(operateTimeEnd);
        bo.setMaxRows(maxRows);
        return R.ok(rpmProjectService.listProcessTrace(bo));
    }

    @SaCheckPermission("rpm:processRecord:query")
    @Log(title = "项目过程记录", businessType = BusinessType.EXPORT)
    @PostMapping("/{projectId}/processTrace/export")
    public void exportProcessTrace(
        @NotNull(message = "主键不能为空") @PathVariable Long projectId,
        @RequestParam(value = "changeType", required = false) String changeType,
        @RequestParam(value = "traceType", required = false) String traceType,
        @RequestParam(value = "operatorUserId", required = false) Long operatorUserId,
        @RequestParam(value = "operateTimeBegin", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeBegin,
        @RequestParam(value = "operateTimeEnd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeEnd,
        @RequestParam(value = "maxRows", required = false) Integer maxRows,
        HttpServletResponse response) {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setChangeType(changeType);
        bo.setTraceType(traceType);
        bo.setOperatorUserId(operatorUserId);
        bo.setOperateTimeBegin(operateTimeBegin);
        bo.setOperateTimeEnd(operateTimeEnd);
        bo.setMaxRows(maxRows);
        rpmProjectService.exportProcessTrace(bo, response);
    }

    @SaCheckPermission("rpm:processRecord:query")
    @GetMapping("/{projectId}/statusLog/list")
    public R<List<RpmProjectStatusLogVo>> listStatusLogs(
        @NotNull(message = "主键不能为空") @PathVariable Long projectId,
        @RequestParam(value = "changeType", required = false) String changeType,
        @RequestParam(value = "operatorUserId", required = false) Long operatorUserId,
        @RequestParam(value = "operateTimeBegin", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeBegin,
        @RequestParam(value = "operateTimeEnd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeEnd,
        @RequestParam(value = "maxRows", required = false) Integer maxRows) {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setChangeType(changeType);
        bo.setOperatorUserId(operatorUserId);
        bo.setOperateTimeBegin(operateTimeBegin);
        bo.setOperateTimeEnd(operateTimeEnd);
        bo.setMaxRows(maxRows);
        return R.ok(rpmProjectService.listProjectStatusLogs(bo));
    }

    @SaCheckPermission("rpm:processRecord:query")
    @Log(title = "项目变更履历", businessType = BusinessType.EXPORT)
    @PostMapping("/{projectId}/statusLog/export")
    public void exportStatusLogs(
        @NotNull(message = "主键不能为空") @PathVariable Long projectId,
        @RequestParam(value = "changeType", required = false) String changeType,
        @RequestParam(value = "operatorUserId", required = false) Long operatorUserId,
        @RequestParam(value = "operateTimeBegin", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeBegin,
        @RequestParam(value = "operateTimeEnd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date operateTimeEnd,
        @RequestParam(value = "maxRows", required = false) Integer maxRows,
        HttpServletResponse response) {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setChangeType(changeType);
        bo.setOperatorUserId(operatorUserId);
        bo.setOperateTimeBegin(operateTimeBegin);
        bo.setOperateTimeEnd(operateTimeEnd);
        bo.setMaxRows(maxRows);
        rpmProjectService.exportProjectStatusLogs(bo, response);
    }
}
