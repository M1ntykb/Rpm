package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;
import org.dromara.rpm.service.IRpmProjectClosureService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目结题归档信息
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/closure")
public class RpmProjectClosureController extends BaseController {

    private final IRpmProjectClosureService closureService;

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{projectId}")
    public R<RpmProjectClosureVo> getInfo(@NotNull(message = "项目ID不能为空") @PathVariable Long projectId) {
        return R.ok(closureService.queryByProjectId(projectId));
    }
}
