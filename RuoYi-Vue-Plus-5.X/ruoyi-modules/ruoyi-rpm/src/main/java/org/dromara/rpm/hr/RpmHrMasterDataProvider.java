package org.dromara.rpm.hr;

import org.dromara.rpm.domain.RpmProject;

/**
 * 人事主数据提供者（M3 占位，正式对接外部 HR 时可新增实现）。
 */
public interface RpmHrMasterDataProvider {

    RpmHrMasterDataProviderType providerType();

    boolean isConfigured();

    boolean isAvailable();

    /**
     * 按项目解析人事主数据中的负责人。
     */
    RpmHrLeaderSnapshot resolveProjectLeader(RpmProject project);
}
