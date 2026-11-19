package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;
import org.dromara.rpm.domain.vo.RpmProjectManageOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;

import jakarta.servlet.http.HttpServletResponse;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 科研项目（申报）服务
 */
public interface IRpmProjectService {

    RpmProjectVo queryById(Long projectId);

    /** 申请人预检专用：校验写入归属后读取原实体，保留租户等规则上下文，不直接返回给客户端。 */
    RpmProject queryForApplyCheck(Long projectId);

    /**
     * 项目管理-详情聚合概览
     */
    RpmProjectManageOverviewVo getManageOverview(Long projectId);

    /**
     * 项目管理-批量聚合概览（用于卡片视图避免 N+1）
     */
    Map<Long, RpmProjectManageOverviewVo> getManageOverviewBatch(Collection<Long> projectIds);

    /**
     * 项目结构化变更履历（申报/审批/状态等写入 {@code rpm_project_status_log} 的记录）
     */
    List<RpmProjectStatusLogVo> listProjectStatusLogs(RpmProjectTraceQueryBo bo);

    /**
     * 导出项目变更履历 Excel（概要设计：变更类结构化日志可导出）
     */
    void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response);

    /**
     * 项目流程与留痕时间线（结构化履历 + 预/正式申报审批留痕，按时间倒序）
     */
    List<RpmProjectProcessTraceVo> listProcessTrace(RpmProjectTraceQueryBo bo);

    /**
     * 导出项目流程与留痕时间线 Excel（与 listProcessTrace 筛选口径一致）
     */
    void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response);

    TableDataInfo<RpmProjectVo> queryPageList(RpmProjectQueryBo bo, PageQuery pageQuery);

    List<RpmProjectVo> queryList(RpmProjectQueryBo bo);

    /**
     * 与 {@link #queryList} 同一筛选口径的计数（导出上限检查，避免先加载再截断）。
     */
    long countQueryList(RpmProjectQueryBo bo);

    /**
     * 导出项目申报列表（按查询条件全量，与列表筛选一致）
     */
    void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response);

    Boolean insertByBo(RpmProjectSaveBo bo);

    Boolean updateByBo(RpmProjectSaveBo bo);

    /**
     * 按当前项目主表的承担部门/负责人，刷新关联子表冗余列（与列表数据权限口径一致）。
     * 在绕过 {@link #updateByBo} 直接更新项目主表后（如字段变更审批通过）应调用。
     */
    void refreshChildDataScopeForProject(Long projectId);

    Boolean deleteByIds(Collection<Long> ids);

    Boolean deleteHistoricalDraftByIds(Collection<Long> ids);

    /**
     * 草稿 → 预申报
     */
    Boolean submitPreApply(Long projectId);

    /**
     * 预申报 → 正式申报
     */
    Boolean submitFormalApply(Long projectId);

    /**
     * 在研项目申请完结（门禁通过后起结题审批流，办结后才 COMPLETED）
     */
    Boolean submitComplete(Long projectId);

    /**
     * 预申报工作流办结回写
     */
    void finishPreApplyFromWorkflow(Long projectId, boolean approved, String message, Long operatorId, Long flowInstanceId);

    /**
     * 结题审批通过后执行项目完结（内部/流程回调）
     */
    Boolean applyCompleteFromWorkflow(Long projectId, Long operatorId);

    /**
     * 结题审批驳回后恢复在研（内部/流程回调）
     */
    Boolean revertClosingFromWorkflow(Long projectId, Long operatorId, String message);

    /**
     * 在研项目主动终止（校验轻于结题，无里程碑/成果门禁）
     */
    Boolean submitTerminate(Long projectId, String remark);

    /**
     * 工作流审批通过后执行项目终止（内部/流程回调）
     */
    Boolean applyTerminateFromWorkflow(Long projectId, String remark, Long operatorId);

    /**
     * 科研管理员将已终止项目恢复为在研（经费/成果/里程碑等历史数据保留）
     */
    Boolean restoreFromTerminate(Long projectId, String restoreRemark, Long operatorId);

    /**
     * 在研业务前置校验：项目必须为在研状态
     */
    void ensureInProgress(Long projectId);

    /**
     * 在研模块读操作校验：在研、系统完结(COMPLETED)或结题/归档(CLOSED/ARCHIVED)均可查（后者仅只读）
     */
    void ensureInProgressOrCompleted(Long projectId);

    /**
     * 在研模块写操作校验：已完结项目禁止写入
     */
    void ensureNotCompleted(Long projectId);

    /**
     * 非草稿申报阶段且未处于结题/归档等终态时，允许发起「项目状态变更申请」（覆盖筹备/立项审批中/变更审批中/在研/暂停/待验收等，具体 from→to 以后端迁移规则为准）。
     */
    void ensureEligibleForStatusRequest(Long projectId);

    /**
     * 申报阶段经费预算可读：筹备/立项审批中，或在研查看历史申报预算
     */
    void ensureApplyBudgetReadable(Long projectId);

    /**
     * 申报阶段经费预算可写：未进入正式申报锁定前
     */
    void ensureApplyBudgetWritable(Long projectId);

    /**
     * 项目材料上传/删除：已结题归档项目禁止写入
     */
    void ensureProjectFileWritable(Long projectId);

    /**
     * 状态变更申请审批通过后：按约定快照更新项目状态并写入 rpm_project_status_log
     */
    void applyApprovedProjectStatusChange(Long projectId, String fromStatus, String toStatus, String reason);

    /**
     * 当前用户数据权限下，可查询在研模块列表（里程碑等）的项目主键集合。
     * 口径与 {@link #ensureInProgressOrCompleted(Long)} 对单项目的可读状态一致。
     */
    List<Long> listProjectIdsForInResearchModuleRead();

    /**
     * 当前用户数据权限下，月度/阶段填报等「未结题终态」模块列表可用的项目主键。
     * 口径与 {@link #ensureNotCompleted(Long)} 一致（排除 COMPLETED/CLOSED/ARCHIVED）。
     */
    List<Long> listProjectIdsForOngoingBusinessRead();

    /**
     * 首页概览统计
     */
    RpmDashboardSummaryVo getDashboardSummary();

    /**
     * 首页近期事项
     */
    List<RpmDashboardTodoVo> getDashboardTodos();

    /**
     * 首页趋势数据（近N个月）
     */
    List<RpmDashboardTrendVo> getDashboardTrends(Integer months);

    /**
     * 是否为历史补录草稿
     */
    boolean isHistoricalDraft(RpmProject project);

    /**
     * 当前用户是否处于该项目的资料补全编辑态
     */
    boolean isArchiveSupplementEditing(Long projectId);

    /**
     * 历史补录草稿或资料补全编辑态下允许写入归档相关数据
     */
    void ensureHistoricalArchiveWritable(Long projectId);

    /**
     * 允许从申报附件识别填充（草稿、历史补录草稿、资料补全编辑态）
     */
    void ensureApplyFormParseAllowed(Long projectId);

    /**
     * 校验当前用户可访问该项目行（含个人申报草稿隔离）；不可见时与「项目不存在」同口径。
     */
    void ensureProjectAccessible(Long projectId);

    /**
     * 项目归属只读校验（附属资源按 ID 查询 / lifecycle 前调用，防 IDOR）。
     * <p>超管与科研管理角色（rpm_admin/rpm_manager）例外；含个人申报草稿口径；
     * 标准项目仍要求当前用户为创建人/负责人/申报人/项目成员（STANDARD 口径不放宽）。</p>
     * <p>专项（OPEN_TOPIC/COOP_RD）：在 {@code selectById} 数据权限已放行时即视为可读，
     * 与专项管理列表可见性对齐（不误用标准列表的 STANDARD 过滤；
     * {@link #ensureProjectAccessible(Long)} 同样仅 selectById，不走 queryList）。</p>
     * <p>写入请用 {@link #ensureProjectWriteAffiliated(Long)}。</p>
     * <p>不可访问时与「项目不存在」同口径。</p>
     */
    void ensureProjectAffiliated(Long projectId);

    /**
     * 项目归属写入校验（成果/材料/月报等增删改前调用）。
     * <p>专项与标准一致：须为创建人/负责人/申报人/项目成员，或超管/科研管理角色；
     * 不因专项可读而放行非成员写入。不可访问时与「项目不存在」同口径。</p>
     */
    void ensureProjectWriteAffiliated(Long projectId);

    /**
     * 普通 SYSTEM 项目：科研管理员核对材料后确认归档（COMPLETED → ARCHIVED）。
     * <p>与历史补录 {@code PUT /rpm/projectArchive/confirm/{id}} 数据通道不同；已 ARCHIVED 直接成功且不重复写日志。</p>
     */
    Boolean confirmSystemArchive(Long projectId);

    /**
     * 生成租户内项目编号（立项/历史归档确认时复用）。
     * 规则：HKYGS + 年份 + - + 类别 + 流水，如 HKYGS2026-C1。
     */
    String generateProjectNo(String projectCategory);

    /**
     * 按赛道生成编号：开放课题 K、合作研发 H。
     */
    String generateProjectNo(String projectCategory, String projectKind);
}
