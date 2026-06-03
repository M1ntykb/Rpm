package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmApplyFormParseBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.service.IRpmProjectApplyFormParseService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 科研项目申报表 · 附件智能识别（docx / pdf）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/applyForm")
public class RpmProjectApplyFormController extends BaseController {

    private final IRpmProjectApplyFormParseService applyFormParseService;

    @SaCheckPermission(value = {"rpm:project:edit", "rpm:projectArchive:edit", "rpm:projectArchive:supplement"}, mode = SaMode.OR)
    @Log(title = "申报表附件识别", businessType = BusinessType.OTHER)
    @PostMapping("/parse/{projectId}")
    public R<RpmApplyFormParseVo> parseFromAttachment(
        @NotNull(message = "项目ID不能为空") @PathVariable Long projectId,
        @Valid @RequestBody RpmApplyFormParseBo bo) {
        return R.ok(applyFormParseService.parseFromOss(projectId, bo));
    }
}
