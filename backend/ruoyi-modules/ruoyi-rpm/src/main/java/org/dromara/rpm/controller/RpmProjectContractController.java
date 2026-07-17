package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmProjectContractBo;
import org.dromara.rpm.domain.vo.RpmProjectContractVo;
import org.dromara.rpm.service.IRpmProjectContractService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 科研项目合同台账
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/contract")
public class RpmProjectContractController extends BaseController {

    private final IRpmProjectContractService contractService;

    @SaCheckPermission("rpm:contract:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectContractVo> list(@Validated(QueryGroup.class) RpmProjectContractBo bo, PageQuery pageQuery) {
        return contractService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:contract:export")
    @Log(title = "项目合同", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(@Validated(QueryGroup.class) RpmProjectContractBo bo, HttpServletResponse response) {
        List<RpmProjectContractVo> list = contractService.queryList(bo);
        ExcelUtil.exportExcel(list, "项目合同", RpmProjectContractVo.class, response);
    }

    @SaCheckPermission("rpm:contract:query")
    @GetMapping("/{contractId}")
    public R<RpmProjectContractVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long contractId) {
        return R.ok(contractService.queryById(contractId));
    }

    @SaCheckPermission("rpm:contract:add")
    @Log(title = "合同附件识别", businessType = BusinessType.OTHER)
    @PostMapping("/parse")
    public R<RpmProjectContractVo> parse(@RequestBody RpmProjectContractBo bo) {
        return R.ok(contractService.parseAttachment(bo));
    }

    @SaCheckPermission("rpm:contract:add")
    @Log(title = "项目合同", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectContractBo bo) {
        return toAjax(contractService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:contract:edit")
    @Log(title = "项目合同", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectContractBo bo) {
        return toAjax(contractService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:contract:remove")
    @Log(title = "项目合同", businessType = BusinessType.DELETE)
    @DeleteMapping("/{contractIds}")
    public R<Void> remove(@PathVariable Long[] contractIds) {
        return toAjax(contractService.deleteWithValidByIds(Arrays.asList(contractIds), true));
    }
}
