package org.dromara.rpm.hr;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.service.UserService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.springframework.stereotype.Component;

/**
 * 本地回落：以项目 {@code leader_user_id} 为权威，经系统用户服务补全昵称。
 */
@Component
@RequiredArgsConstructor
public class RpmLocalHrMasterDataProvider implements RpmHrMasterDataProvider {

    private final UserService userService;

    @Override
    public RpmHrMasterDataProviderType providerType() {
        return RpmHrMasterDataProviderType.LOCAL;
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public RpmHrLeaderSnapshot resolveProjectLeader(RpmProject project) {
        RpmHrLeaderSnapshot snapshot = new RpmHrLeaderSnapshot();
        if (project == null || project.getLeaderUserId() == null) {
            snapshot.setResolved(false);
            snapshot.setHintMessage("项目未设置负责人");
            return snapshot;
        }
        snapshot.setLeaderUserId(project.getLeaderUserId());
        snapshot.setUndertakingDeptId(project.getUndertakingDeptId());
        String nick = userService.selectNicknameById(project.getLeaderUserId());
        snapshot.setLeaderNickName(StringUtils.blankToDefault(nick, String.valueOf(project.getLeaderUserId())));
        snapshot.setResolved(true);
        snapshot.setHintMessage("LOCAL：回落系统用户主数据");
        return snapshot;
    }
}
