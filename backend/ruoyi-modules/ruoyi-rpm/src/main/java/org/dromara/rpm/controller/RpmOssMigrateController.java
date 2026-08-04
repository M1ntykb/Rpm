package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.TenantConstants;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmOssMigrateReportVo;
import org.dromara.rpm.service.IRpmOssMigrateService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * RPM OSS 存量附件迁移（超级管理员）。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/oss")
public class RpmOssMigrateController extends BaseController {

    private final IRpmOssMigrateService migrateService;

    /**
     * 扫描并迁移 RPM 业务附件与用户头像到分区路径。
     *
     * @param dryRun 默认 true，仅预演不改存储
     */
    // 安全：声明式角色校验（与方法内 isSuperAdmin 双保险），避免依赖手工判断的纵深防御缺口
    @SaCheckRole(TenantConstants.SUPER_ADMIN_ROLE_KEY)
    @Log(title = "RPM附件迁移", businessType = BusinessType.UPDATE)
    @PostMapping("/migrate")
    public R<RpmOssMigrateReportVo> migrate(@RequestParam(defaultValue = "true") boolean dryRun) {
        if (!LoginHelper.isSuperAdmin()) {
            return R.fail("仅超级管理员可执行附件迁移");
        }
        return R.ok(migrateService.migrate(dryRun));
    }
}
