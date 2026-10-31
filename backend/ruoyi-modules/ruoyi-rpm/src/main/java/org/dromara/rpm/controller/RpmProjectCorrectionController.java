package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.rpm.domain.vo.RpmProjectCorrectionVo;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/correction")
public class RpmProjectCorrectionController {
    private final IRpmProjectCorrectionService correctionService;

    @SaCheckPermission(value = {"rpm:project:query", "rpm:approval:query", "workflow:task:approve"}, mode = SaMode.OR)
    @GetMapping("/{projectId}")
    public R<List<RpmProjectCorrectionVo>> list(@NotNull @PathVariable Long projectId) {
        return R.ok(correctionService.listByProject(projectId));
    }
}
