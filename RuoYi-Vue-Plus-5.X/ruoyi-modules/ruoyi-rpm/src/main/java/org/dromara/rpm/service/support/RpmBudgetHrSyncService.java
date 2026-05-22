package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.service.UserService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmHrMasterProperties;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderStatusVo;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderSyncResultVo;
import org.dromara.rpm.hr.RpmExternalHrMasterDataProvider;
import org.dromara.rpm.hr.RpmHrLeaderSnapshot;
import org.dromara.rpm.hr.RpmHrMasterDataProvider;
import org.dromara.rpm.hr.RpmHrMasterDataProviderType;
import org.dromara.rpm.hr.RpmLocalHrMasterDataProvider;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 预算版本流 · 人事主数据负责人同步（M3 占位）。
 */
@Service
@DS("slave")
@RequiredArgsConstructor
public class RpmBudgetHrSyncService {

    private final RpmHrMasterProperties hrMasterProperties;
    private final RpmLocalHrMasterDataProvider localProvider;
    private final RpmExternalHrMasterDataProvider externalProvider;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final UserService userService;

    public RpmBudgetHrLeaderStatusVo queryLeaderStatus(Long projectId) {
        RpmProject project = mustGetProject(projectId);
        RpmHrMasterDataProvider provider = activeProvider();
        RpmHrLeaderSnapshot hr = provider.resolveProjectLeader(project);
        return toStatusVo(project, provider, hr);
    }

    @Transactional(rollbackFor = Exception.class)
    public RpmBudgetHrLeaderSyncResultVo syncLeaderFromHr(Long projectId) {
        RpmProject project = mustGetProject(projectId);
        RpmHrMasterDataProvider provider = activeProvider();
        if (!provider.isAvailable()) {
            throw RpmBudgetErrorMessages.hrProviderUnavailable();
        }
        RpmHrLeaderSnapshot hr = provider.resolveProjectLeader(project);
        if (!hr.isResolved() || hr.getLeaderUserId() == null) {
            throw RpmBudgetErrorMessages.hrLeaderNotResolved();
        }

        RpmBudgetHrLeaderSyncResultVo result = new RpmBudgetHrLeaderSyncResultVo();
        result.setProjectId(projectId);
        result.setPreviousLeaderUserId(project.getLeaderUserId());
        result.setNewLeaderUserId(hr.getLeaderUserId());
        result.setHintMessage(hr.getHintMessage());

        if (Objects.equals(project.getLeaderUserId(), hr.getLeaderUserId())
            && Objects.equals(project.getUndertakingDeptId(), hr.getUndertakingDeptId())) {
            result.setSynced(false);
            result.setDraftBudgetVersionsUpdated(refreshDraftBudgetScopes(project, 0));
            return result;
        }

        project.setLeaderUserId(hr.getLeaderUserId());
        if (hr.getUndertakingDeptId() != null) {
            project.setUndertakingDeptId(hr.getUndertakingDeptId());
        }
        projectMapper.updateById(project);
        result.setSynced(true);
        result.setDraftBudgetVersionsUpdated(refreshDraftBudgetScopes(project, null));
        return result;
    }

    public void syncLeaderOnLockIfEnabled(Long projectId) {
        if (!hrMasterProperties.isSyncOnLock()) {
            return;
        }
        syncLeaderFromHr(projectId);
    }

    private int refreshDraftBudgetScopes(RpmProject project, Integer fixedCount) {
        if (fixedCount != null) {
            return fixedCount;
        }
        List<RpmProjectBudget> drafts = budgetMapper.selectList(
            Wrappers.<RpmProjectBudget>lambdaQuery()
                .eq(RpmProjectBudget::getProjectId, project.getProjectId())
                .eq(RpmProjectBudget::getBudgetStatus, RpmBudgetVersionRules.STATUS_DRAFT));
        int updated = 0;
        for (RpmProjectBudget draft : drafts) {
            draft.setLeaderUserId(project.getLeaderUserId());
            draft.setUndertakingDeptId(project.getUndertakingDeptId());
            budgetMapper.updateById(draft);
            List<RpmProjectBudgetItem> items = budgetItemMapper.selectList(
                Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, draft.getBudgetId()));
            for (RpmProjectBudgetItem item : items) {
                item.setLeaderUserId(project.getLeaderUserId());
                item.setUndertakingDeptId(project.getUndertakingDeptId());
                budgetItemMapper.updateById(item);
            }
            updated++;
        }
        return updated;
    }

    private RpmBudgetHrLeaderStatusVo toStatusVo(RpmProject project, RpmHrMasterDataProvider provider, RpmHrLeaderSnapshot hr) {
        RpmBudgetHrLeaderStatusVo vo = new RpmBudgetHrLeaderStatusVo();
        vo.setProjectId(project.getProjectId());
        vo.setProviderType(provider.providerType().name());
        vo.setConfigured(provider.isConfigured());
        vo.setAvailable(provider.isAvailable());
        vo.setProjectLeaderUserId(project.getLeaderUserId());
        vo.setProjectLeaderNickName(resolveNickName(project.getLeaderUserId()));
        if (hr.isResolved()) {
            vo.setHrLeaderUserId(hr.getLeaderUserId());
            vo.setHrLeaderNickName(StringUtils.blankToDefault(hr.getLeaderNickName(), resolveNickName(hr.getLeaderUserId())));
            vo.setLeaderMatched(Objects.equals(project.getLeaderUserId(), hr.getLeaderUserId()));
        } else {
            vo.setLeaderMatched(false);
        }
        vo.setHintMessage(hr.getHintMessage());
        return vo;
    }

    private String resolveNickName(Long userId) {
        if (userId == null) {
            return null;
        }
        return userService.selectNicknameById(userId);
    }

    private RpmHrMasterDataProvider activeProvider() {
        RpmHrMasterDataProviderType type = RpmHrMasterDataProviderType.fromCode(hrMasterProperties.getProvider());
        if (type == RpmHrMasterDataProviderType.EXTERNAL) {
            return externalProvider;
        }
        return localProvider;
    }

    private RpmProject mustGetProject(Long projectId) {
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        return project;
    }
}
