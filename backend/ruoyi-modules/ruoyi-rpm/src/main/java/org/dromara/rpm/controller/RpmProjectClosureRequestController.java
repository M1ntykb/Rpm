package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmProjectClosureRequestVo;
import org.dromara.rpm.service.IRpmProjectClosureRequestService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目结题完结申请（流程办理查询）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/closureRequest")
public class RpmProjectClosureRequestController extends BaseController {

    private final IRpmProjectClosureRequestService closureRequestService;

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{requestId}")
    public R<RpmProjectClosureRequestVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long requestId) {
        return R.ok(closureRequestService.queryById(requestId));
    }
}
