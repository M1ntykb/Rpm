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
import org.dromara.rpm.domain.bo.RpmInvoiceRecordBo;
import org.dromara.rpm.domain.vo.RpmInvoiceRecordVo;
import org.dromara.rpm.service.IRpmInvoiceRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 账单上传（本地解析填单 + 经费预算科目归类，不验真）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/invoice")
public class RpmInvoiceRecordController extends BaseController {

    private final IRpmInvoiceRecordService invoiceRecordService;

    @SaCheckPermission("rpm:invoice:list")
    @GetMapping("/list")
    public TableDataInfo<RpmInvoiceRecordVo> list(@Validated(QueryGroup.class) RpmInvoiceRecordBo bo, PageQuery pageQuery) {
        return invoiceRecordService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:invoice:export")
    @Log(title = "账单上传", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(@Validated(QueryGroup.class) RpmInvoiceRecordBo bo, HttpServletResponse response) {
        List<RpmInvoiceRecordVo> list = invoiceRecordService.queryList(bo);
        ExcelUtil.exportExcel(list, "账单归集", RpmInvoiceRecordVo.class, response);
    }

    @SaCheckPermission("rpm:invoice:query")
    @GetMapping("/{invoiceId}")
    public R<RpmInvoiceRecordVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long invoiceId) {
        return R.ok(invoiceRecordService.queryById(invoiceId));
    }

    @SaCheckPermission("rpm:invoice:add")
    @Log(title = "发票识别", businessType = BusinessType.OTHER)
    @PostMapping("/parse")
    public R<List<RpmInvoiceRecordVo>> parse(@RequestBody RpmInvoiceRecordBo bo) {
        return R.ok(invoiceRecordService.parseOssFiles(bo));
    }

    @SaCheckPermission("rpm:invoice:add")
    @Log(title = "发票识别", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmInvoiceRecordBo bo) {
        return toAjax(invoiceRecordService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:invoice:edit")
    @Log(title = "发票识别", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmInvoiceRecordBo bo) {
        return toAjax(invoiceRecordService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:invoice:remove")
    @Log(title = "发票识别", businessType = BusinessType.DELETE)
    @DeleteMapping("/{invoiceIds}")
    public R<Void> remove(@PathVariable Long[] invoiceIds) {
        return toAjax(invoiceRecordService.deleteWithValidByIds(Arrays.asList(invoiceIds), true));
    }

    @SaCheckPermission("rpm:invoice:toExecution")
    @Log(title = "发票入账", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping("/toExecution")
    public R<Integer> toExecution(@RequestBody RpmInvoiceRecordBo bo) {
        return R.ok(invoiceRecordService.toExecution(bo));
    }
}
