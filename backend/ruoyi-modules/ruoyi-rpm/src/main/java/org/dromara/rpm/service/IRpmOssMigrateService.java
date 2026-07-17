package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmOssMigrateReportVo;

/**
 * RPM / 用户头像 OSS 存量迁移服务。
 */
public interface IRpmOssMigrateService {

    /**
     * 扫描候选附件并执行迁移（或 dry-run 预演）。
     *
     * @param dryRun true 时仅报告 WOULD_MIGRATE，不改 MinIO 与 sys_oss
     * @return 迁移汇总与明细
     */
    RpmOssMigrateReportVo migrate(boolean dryRun);
}
