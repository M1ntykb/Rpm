package org.dromara.rpm.hr;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.config.RpmHrMasterProperties;
import org.dromara.rpm.domain.RpmProject;
import org.springframework.stereotype.Component;

/**
 * 外部人事接口占位：配置未就绪时不可用；就绪后暂回落 LOCAL 并标记占位提示。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RpmExternalHrMasterDataProvider implements RpmHrMasterDataProvider {

    private final RpmHrMasterProperties hrMasterProperties;
    private final RpmLocalHrMasterDataProvider localProvider;

    @Override
    public RpmHrMasterDataProviderType providerType() {
        return RpmHrMasterDataProviderType.EXTERNAL;
    }

    @Override
    public boolean isConfigured() {
        RpmHrMasterProperties.External external = hrMasterProperties.getExternal();
        return external.isEnabled() && external.getBaseUrl() != null && !external.getBaseUrl().isBlank();
    }

    @Override
    public boolean isAvailable() {
        return isConfigured();
    }

    @Override
    public RpmHrLeaderSnapshot resolveProjectLeader(RpmProject project) {
        if (!isConfigured()) {
            RpmHrLeaderSnapshot snapshot = new RpmHrLeaderSnapshot();
            snapshot.setResolved(false);
            snapshot.setHintMessage("外部人事接口未配置（rpm.hr.external.enabled/baseUrl）");
            return snapshot;
        }
        log.info("EXTERNAL HR placeholder: skip real HTTP for projectId={}, baseUrl={}",
            project == null ? null : project.getProjectId(),
            hrMasterProperties.getExternal().getBaseUrl());
        if (hrMasterProperties.getExternal().isFallbackToLocal()) {
            RpmHrLeaderSnapshot local = localProvider.resolveProjectLeader(project);
            local.setHintMessage("EXTERNAL 占位：暂未实现 HTTP，已回落 LOCAL");
            return local;
        }
        RpmHrLeaderSnapshot snapshot = new RpmHrLeaderSnapshot();
        snapshot.setResolved(false);
        snapshot.setHintMessage("外部人事接口占位：未实现 HTTP 且未开启 fallbackToLocal");
        return snapshot;
    }
}
