package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveQueryBo;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmHistoricalArchiveDetailVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.service.IRpmHistoricalProjectArchiveService;
import org.dromara.rpm.service.IRpmProjectClosureService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmHistoricalArchiveErrorMessages;
import org.dromara.rpm.service.support.RpmHistoricalArchiveSupplementSessionStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 历史项目归档服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmHistoricalProjectArchiveServiceImpl implements IRpmHistoricalProjectArchiveService {

    private static final String APPLY_FORMAL = "2";
    private static final String MEMBER_ROLE_DECL = "DECL";

    private final RpmProjectMapper projectMapper;
    private final RpmProjectMemberMapper projectMemberMapper;
    private final IRpmProjectService projectService;
    private final IRpmProjectClosureService closureService;
    private final RpmProjectStatusLogService statusLogService;
    private final RpmHistoricalArchiveSupplementSessionStore supplementSessionStore;

    @Override
    public TableDataInfo<RpmProjectVo> queryPageList(RpmHistoricalArchiveQueryBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmProject> lqw = Wrappers.lambdaQuery();
        lqw.eq(RpmProject::getEntrySource, RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL);
        lqw.like(StringUtils.isNotBlank(bo.getProjectNo()), RpmProject::getProjectNo, bo.getProjectNo());
        lqw.like(StringUtils.isNotBlank(bo.getProjectName()), RpmProject::getProjectName, bo.getProjectName());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectCategory()), RpmProject::getProjectCategory, bo.getProjectCategory());
        lqw.eq(StringUtils.isNotBlank(bo.getSubjectAttribute()), RpmProject::getSubjectAttribute, bo.getSubjectAttribute());
        lqw.eq(bo.getUndertakingDeptId() != null, RpmProject::getUndertakingDeptId, bo.getUndertakingDeptId());
        if ("draft".equalsIgnoreCase(bo.getArchiveTab())) {
            lqw.eq(RpmProject::getProjectStatus, RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        } else if ("archived".equalsIgnoreCase(bo.getArchiveTab())) {
            lqw.eq(RpmProject::getProjectStatus, "ARCHIVED");
        }
        lqw.orderByDesc(RpmProject::getUpdateTime);
        lqw.orderByDesc(RpmProject::getCreateTime);
        Page<RpmProjectVo> page = projectMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmHistoricalArchiveDetailVo queryDetail(Long projectId) {
        RpmProjectVo project = projectService.queryById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmHistoricalArchiveDetailVo detail = new RpmHistoricalArchiveDetailVo();
        copyProjectVo(project, detail);
        detail.setClosure(closureService.queryByProjectId(projectId));
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDraft() {
        RpmProject add = new RpmProject();
        add.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL);
        add.setProjectStatus(RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        add.setApplyStatus(APPLY_FORMAL);
        add.setProjectName("历史项目补录草稿");
        add.setProjectCategory("O");
        add.setTotalBudgetAmount(BigDecimal.ZERO);
        if (LoginHelper.isLogin()) {
            add.setLeaderUserId(LoginHelper.getUserId());
            add.setUndertakingDeptId(LoginHelper.getDeptId());
            add.setApplicantUserId(LoginHelper.getUserId());
            add.setApplicantName(LoginHelper.getUsername());
        }
        projectMapper.insert(add);
        return add.getProjectId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateDraft(RpmHistoricalArchiveSaveBo bo) {
        RpmProject exist = mustHistoricalDraft(bo.getProjectId());
        // 归属校验：仅补录创建人/负责人/成员或管理角色可改（防任意登录用户改他人补录草稿）
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        applyProjectFields(exist, bo);
        projectMapper.updateById(exist);
        saveProjectMembers(bo.getProjectId(), bo.getMemberList());
        closureService.upsertByProjectId(bo.getProjectId(), bo);
        syncChildScope(exist);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean confirmArchive(Long projectId) {
        RpmProject exist = mustHistoricalDraft(projectId);
        projectService.ensureProjectWriteAffiliated(projectId);
        validateBeforeConfirm(exist, projectId);
        String beforeStatus = exist.getProjectStatus();
        if (StringUtils.isBlank(exist.getProjectNo())) {
            exist.setProjectNo(projectService.generateProjectNo(exist.getProjectCategory()));
        }
        Date now = new Date();
        exist.setProjectStatus("ARCHIVED");
        exist.setArchiveConfirmTime(now);
        if (LoginHelper.isLogin()) {
            exist.setArchiveConfirmBy(LoginHelper.getUserId());
        }
        if (exist.getApprovePassTime() == null) {
            exist.setApprovePassTime(now);
        }
        projectMapper.updateById(exist);
        closureService.upsertByProjectId(projectId, null);
        statusLogService.save(exist, RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_CONFIRM,
            RpmHistoricalArchiveConstants.FIELD_PROJECT_STATUS, beforeStatus, "ARCHIVED",
            "历史项目补录确认归档", LoginHelper.getUserId(), now);
        syncChildScope(exist);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteDraftByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        for (Long id : ids) {
            RpmProject p = projectMapper.selectById(id);
            if (p == null) {
                continue;
            }
            if (!projectService.isHistoricalDraft(p)) {
                throw RpmHistoricalArchiveErrorMessages.deleteForbidden();
            }
            // 删除为破坏性操作，收敛到归属人/管理角色
            projectService.ensureProjectWriteAffiliated(id);
        }
        return projectMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean openSupplement(Long projectId) {
        RpmProject p = projectMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        String status = p.getProjectStatus();
        if (!"CLOSED".equals(status) && !"ARCHIVED".equals(status)) {
            throw RpmHistoricalArchiveErrorMessages.supplementForbidden();
        }
        if (!LoginHelper.isLogin()) {
            throw RpmHistoricalArchiveErrorMessages.supplementNotOpen();
        }
        // 仅项目归属人（负责人/创建人/申报人/成员）或管理角色可开启补全会话
        projectService.ensureProjectWriteAffiliated(projectId);
        supplementSessionStore.open(LoginHelper.getUserId(), projectId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveSupplement(RpmHistoricalArchiveSaveBo bo) {
        // HISTORICAL_DRAFT 在 ensureHistoricalArchiveWritable 会直接放行，须再套写归属守卫
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureHistoricalArchiveWritable(bo.getProjectId());
        RpmProject exist = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (exist == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        String lockedStatus = exist.getProjectStatus();
        applyProjectFields(exist, bo);
        exist.setProjectStatus(lockedStatus);
        exist.setApplyStatus(exist.getApplyStatus());
        exist.setEntrySource(exist.getEntrySource());
        projectMapper.updateById(exist);
        saveProjectMembers(bo.getProjectId(), bo.getMemberList());
        closureService.upsertByProjectId(bo.getProjectId(), bo);
        syncChildScope(exist);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean confirmSupplement(Long projectId) {
        projectService.ensureProjectWriteAffiliated(projectId);
        projectService.ensureHistoricalArchiveWritable(projectId);
        RpmProject p = projectMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (LoginHelper.isLogin()) {
            supplementSessionStore.close(LoginHelper.getUserId(), projectId);
        }
        statusLogService.save(p, RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_SUPPLEMENT,
            null, null, null, "结题/归档项目资料补全确认", LoginHelper.getUserId(), new Date());
        return true;
    }

    private RpmProject mustHistoricalDraft(Long projectId) {
        RpmProject p = projectMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!projectService.isHistoricalDraft(p)) {
            throw RpmHistoricalArchiveErrorMessages.notHistoricalDraft();
        }
        return p;
    }

    private void validateBeforeConfirm(RpmProject p, Long projectId) {
        if (StringUtils.isBlank(p.getProjectName()) || "历史项目补录草稿".equals(p.getProjectName())) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请填写项目名称");
        }
        if (StringUtils.isBlank(p.getProjectCategory()) || "O".equals(p.getProjectCategory())) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请选择项目类别（A/B/C）");
        }
        if (p.getLeaderUserId() == null) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请选择项目负责人");
        }
        if (p.getUndertakingDeptId() == null) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请选择承担部门");
        }
        if (p.getPlanStartDate() == null || p.getPlanEndDate() == null) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请填写计划起止日期");
        }
        var closure = closureService.queryByProjectId(projectId);
        if (closure == null || (StringUtils.isBlank(closure.getClosureSummary())
            && StringUtils.isBlank(closure.getAcceptanceResult()))) {
            throw RpmHistoricalArchiveErrorMessages.confirmValidation("请填写结题摘要或验收结论");
        }
    }

    private void applyProjectFields(RpmProject target, RpmHistoricalArchiveSaveBo bo) {
        if (StringUtils.isNotBlank(bo.getProjectNo())) {
            target.setProjectNo(bo.getProjectNo());
        }
        if (StringUtils.isNotBlank(bo.getProjectName())) {
            target.setProjectName(bo.getProjectName());
        }
        if (StringUtils.isNotBlank(bo.getProjectCategory())) {
            target.setProjectCategory(bo.getProjectCategory());
        }
        if (StringUtils.isNotBlank(bo.getSubjectAttribute())) {
            target.setSubjectAttribute(bo.getSubjectAttribute());
        }
        if (bo.getLeaderUserId() != null) {
            target.setLeaderUserId(bo.getLeaderUserId());
        }
        if (bo.getUndertakingDeptId() != null) {
            target.setUndertakingDeptId(bo.getUndertakingDeptId());
        }
        if (StringUtils.isNotBlank(bo.getReportingUnit())) {
            target.setReportingUnit(bo.getReportingUnit());
        }
        if (StringUtils.isNotBlank(bo.getApplicantName())) {
            target.setApplicantName(bo.getApplicantName());
        }
        if (bo.getPlanStartDate() != null) {
            target.setPlanStartDate(bo.getPlanStartDate());
        }
        if (bo.getPlanEndDate() != null) {
            target.setPlanEndDate(bo.getPlanEndDate());
        }
        if (bo.getApplyFillDate() != null) {
            target.setApplyFillDate(bo.getApplyFillDate());
        }
        if (bo.getActualStartDate() != null) {
            target.setActualStartDate(bo.getActualStartDate());
        }
        if (bo.getActualEndDate() != null) {
            target.setActualEndDate(bo.getActualEndDate());
        }
        if (StringUtils.isNotBlank(bo.getResearchSummary())) {
            target.setResearchSummary(bo.getResearchSummary());
        }
        if (StringUtils.isNotBlank(bo.getBackgroundNecessity())) {
            target.setBackgroundNecessity(bo.getBackgroundNecessity());
        }
        if (StringUtils.isNotBlank(bo.getResearchFoundation())) {
            target.setResearchFoundation(bo.getResearchFoundation());
        }
        if (StringUtils.isNotBlank(bo.getProgressPlan())) {
            target.setProgressPlan(bo.getProgressPlan());
        }
        if (StringUtils.isNotBlank(bo.getExpectedTarget())) {
            target.setExpectedTarget(bo.getExpectedTarget());
        }
        if (StringUtils.isNotBlank(bo.getTechnicalRoute())) {
            target.setTechnicalRoute(bo.getTechnicalRoute());
        }
        if (StringUtils.isNotBlank(bo.getInnovationPoints())) {
            target.setInnovationPoints(bo.getInnovationPoints());
        }
        if (StringUtils.isNotBlank(bo.getExpectedBenefits())) {
            target.setExpectedBenefits(bo.getExpectedBenefits());
        }
        if (StringUtils.isNotBlank(bo.getKeywords())) {
            target.setKeywords(bo.getKeywords());
        }
        if (bo.getTotalBudgetAmount() != null) {
            target.setTotalBudgetAmount(bo.getTotalBudgetAmount());
        }
        if (bo.getAppliedBudgetAmount() != null) {
            target.setAppliedBudgetAmount(bo.getAppliedBudgetAmount());
        }
        if (StringUtils.isNotBlank(bo.getRemark())) {
            target.setRemark(bo.getRemark());
        }
        if (StringUtils.isNotBlank(bo.getApplyAttachmentOssIds())) {
            target.setApplyAttachmentOssIds(bo.getApplyAttachmentOssIds());
        }
    }

    private void saveProjectMembers(Long projectId, List<RpmProjectMemberBo> members) {
        projectMemberMapper.delete(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        if (members == null || members.isEmpty()) {
            return;
        }
        int sort = 0;
        for (RpmProjectMemberBo row : members) {
            if (isMemberRowEmpty(row)) {
                continue;
            }
            RpmProjectMember e = new RpmProjectMember();
            e.setProjectId(projectId);
            e.setMemberName(StringUtils.trim(row.getName()));
            e.setGender(StringUtils.trim(row.getGender()));
            e.setAge(row.getAge());
            e.setEducation(StringUtils.trim(row.getEducation()));
            e.setMajor(StringUtils.trim(row.getMajor()));
            e.setMemberTitle(StringUtils.trim(row.getTitle()));
            e.setMemberPosition(StringUtils.trim(row.getPosition()));
            e.setProjectRole(StringUtils.trim(row.getProjectRole()));
            e.setMemberRole(MEMBER_ROLE_DECL);
            e.setSortOrder(sort++);
            projectMemberMapper.insert(e);
        }
    }

    private static boolean isMemberRowEmpty(RpmProjectMemberBo row) {
        if (row == null) {
            return true;
        }
        if (row.getAge() != null) {
            return false;
        }
        return StringUtils.isBlank(row.getName())
            && StringUtils.isBlank(row.getGender())
            && StringUtils.isBlank(row.getEducation())
            && StringUtils.isBlank(row.getMajor())
            && StringUtils.isBlank(row.getTitle())
            && StringUtils.isBlank(row.getPosition())
            && StringUtils.isBlank(row.getProjectRole());
    }

    private void syncChildScope(RpmProject project) {
        projectService.refreshChildDataScopeForProject(project.getProjectId());
    }

    private static void copyProjectVo(RpmProjectVo from, RpmHistoricalArchiveDetailVo to) {
        to.setProjectId(from.getProjectId());
        to.setPlanId(from.getPlanId());
        to.setProjectNo(from.getProjectNo());
        to.setProjectName(from.getProjectName());
        to.setProjectCategory(from.getProjectCategory());
        to.setSubjectAttribute(from.getSubjectAttribute());
        to.setApplyStatus(from.getApplyStatus());
        to.setProjectStatus(from.getProjectStatus());
        to.setLeaderUserId(from.getLeaderUserId());
        to.setLeaderNickName(from.getLeaderNickName());
        to.setApplicantUserId(from.getApplicantUserId());
        to.setApplicantName(from.getApplicantName());
        to.setUndertakingDeptId(from.getUndertakingDeptId());
        to.setUndertakingDeptName(from.getUndertakingDeptName());
        to.setReportingUnit(from.getReportingUnit());
        to.setPlanStartDate(from.getPlanStartDate());
        to.setPlanEndDate(from.getPlanEndDate());
        to.setApplyFillDate(from.getApplyFillDate());
        to.setActualStartDate(from.getActualStartDate());
        to.setActualEndDate(from.getActualEndDate());
        to.setResearchSummary(from.getResearchSummary());
        to.setBackgroundNecessity(from.getBackgroundNecessity());
        to.setResearchFoundation(from.getResearchFoundation());
        to.setProgressPlan(from.getProgressPlan());
        to.setExpectedTarget(from.getExpectedTarget());
        to.setTechnicalRoute(from.getTechnicalRoute());
        to.setInnovationPoints(from.getInnovationPoints());
        to.setExpectedBenefits(from.getExpectedBenefits());
        to.setKeywords(from.getKeywords());
        to.setTotalBudgetAmount(from.getTotalBudgetAmount());
        to.setAppliedBudgetAmount(from.getAppliedBudgetAmount());
        to.setRemark(from.getRemark());
        to.setApplyAttachmentOssIds(from.getApplyAttachmentOssIds());
        to.setEntrySource(from.getEntrySource());
        to.setArchiveConfirmTime(from.getArchiveConfirmTime());
        to.setArchiveConfirmBy(from.getArchiveConfirmBy());
        to.setArchiveConfirmByName(from.getArchiveConfirmByName());
        to.setMemberList(from.getMemberList());
        to.setCreateTime(from.getCreateTime());
    }
}
