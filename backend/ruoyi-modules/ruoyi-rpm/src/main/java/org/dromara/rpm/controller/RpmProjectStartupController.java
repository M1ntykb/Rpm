package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.rpm.domain.bo.RpmProjectStartupConfirmBo;
import org.dromara.rpm.domain.vo.RpmProjectStartupPlanVo;
import org.dromara.rpm.service.RpmProjectStartupService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/rpm/project/startup")
public class RpmProjectStartupController {
    private final RpmProjectStartupService startupService;

    @SaCheckPermission("rpm:milestone:add")
    @GetMapping("/preview/{projectId}")
    public R<RpmProjectStartupPlanVo> preview(@NotNull @PathVariable Long projectId) {
        return R.ok(startupService.preview(projectId));
    }

    @SaCheckPermission("rpm:milestone:add")
    @PostMapping("/confirm")
    @RepeatSubmit
    @Log(title = "立项后启动确认", businessType = BusinessType.INSERT)
    public R<Integer> confirm(@Validated @RequestBody RpmProjectStartupConfirmBo bo) {
        return R.ok(startupService.confirm(bo));
    }
}
