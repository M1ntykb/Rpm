package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmUserNotifyPreferenceVo;
import org.dromara.rpm.service.IRpmUserNotifyPreferenceService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 我的通知偏好（业务优化 5.6）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/notifyPreference")
public class RpmUserNotifyPreferenceController extends BaseController {

    private final IRpmUserNotifyPreferenceService preferenceService;

    @SaCheckPermission("rpm:message:list")
    @GetMapping("/my")
    public R<List<RpmUserNotifyPreferenceVo>> my() {
        return R.ok(preferenceService.listMy());
    }

    @SaCheckPermission("rpm:message:list")
    @PutMapping("/my/{bizType}")
    public R<Void> saveMy(@NotBlank @PathVariable String bizType, @NotNull @RequestParam Boolean enabled) {
        preferenceService.saveMy(bizType, Boolean.TRUE.equals(enabled));
        return R.ok();
    }
}
