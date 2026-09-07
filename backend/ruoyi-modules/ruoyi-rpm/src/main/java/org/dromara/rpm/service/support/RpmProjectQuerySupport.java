package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.constant.RpmProjectStatus;

import java.util.List;
import java.util.Set;

/**
 * 项目列表/导出查询条件（FIND-07 查询侧收口）。
 */
public final class RpmProjectQuerySupport {

    public static final String APPLY_DRAFT = "0";

    private RpmProjectQuerySupport() {
    }

    public static LambdaQueryWrapper<RpmProject> buildQueryWrapper(RpmProjectQueryBo bo) {
        if (bo == null) {
            bo = new RpmProjectQueryBo();
        }
        LambdaQueryWrapper<RpmProject> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getProjectNo()), RpmProject::getProjectNo, bo.getProjectNo());
        lqw.like(StringUtils.isNotBlank(bo.getProjectName()), RpmProject::getProjectName, bo.getProjectName());
        lqw.eq(StringUtils.isNotBlank(bo.getApplyStatusEq()), RpmProject::getApplyStatus, bo.getApplyStatusEq());
        lqw.ne(StringUtils.isNotBlank(bo.getApplyStatusNe()), RpmProject::getApplyStatus, bo.getApplyStatusNe());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectCategory()), RpmProject::getProjectCategory, bo.getProjectCategory());
        if (StringUtils.isNotBlank(bo.getProjectKind())) {
            if (RpmProjectKind.STANDARD.equals(RpmProjectKind.normalize(bo.getProjectKind()))) {
                lqw.and(w -> w.eq(RpmProject::getProjectKind, RpmProjectKind.STANDARD)
                    .or().isNull(RpmProject::getProjectKind)
                    .or().eq(RpmProject::getProjectKind, ""));
            } else {
                lqw.eq(RpmProject::getProjectKind, RpmProjectKind.normalize(bo.getProjectKind()));
            }
        }
        lqw.eq(StringUtils.isNotBlank(bo.getSubjectAttribute()), RpmProject::getSubjectAttribute, bo.getSubjectAttribute());
        lqw.eq(bo.getUndertakingDeptId() != null, RpmProject::getUndertakingDeptId, bo.getUndertakingDeptId());
        lqw.eq(bo.getLeaderUserId() != null, RpmProject::getLeaderUserId, bo.getLeaderUserId());
        lqw.eq(StringUtils.isNotBlank(bo.getEntrySourceEq()), RpmProject::getEntrySource, bo.getEntrySourceEq());
        if (bo.getExcludeHistoricalDraft() == null) {
            bo.setExcludeHistoricalDraft(true);
        }
        if (Boolean.TRUE.equals(bo.getExcludeHistoricalDraft())) {
            lqw.ne(RpmProject::getProjectStatus, RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        }
        appendPersonalDraftVisibilityFilter(lqw);
        lqw.ge(bo.getApprovePassTimeBegin() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeBegin());
        lqw.le(bo.getApprovePassTimeEnd() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeEnd());
        if (StringUtils.isNotBlank(bo.getProjectStatusIn())) {
            List<String> inList = java.util.Arrays.stream(bo.getProjectStatusIn().split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
            if (!inList.isEmpty()) {
                lqw.in(RpmProject::getProjectStatus, inList);
            }
            lqw.orderByDesc(RpmProject::getApprovePassTime);
            lqw.orderByDesc(RpmProject::getCreateTime);
        } else {
            lqw.eq(StringUtils.isNotBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus, bo.getProjectStatusEq());
            lqw.notIn(StringUtils.isBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus,
                RpmProjectStatus.CLOSED, RpmProjectStatus.ARCHIVED);
            lqw.orderByDesc(RpmProject::getCreateTime);
        }
        return lqw;
    }

    public static void appendPersonalDraftVisibilityFilter(LambdaQueryWrapper<RpmProject> lqw) {
        if (!LoginHelper.isLogin() || LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return;
        }
        Long uid = loginUser.getUserId();
        lqw.and(w -> w
            .ne(RpmProject::getApplyStatus, APPLY_DRAFT)
            .or(o -> o.eq(RpmProject::getApplyStatus, APPLY_DRAFT)
                .and(a -> a.eq(RpmProject::getApplicantUserId, uid)
                    .or()
                    .eq(RpmProject::getCreateBy, uid))));
    }
}
