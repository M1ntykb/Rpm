package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmNoticeBo;
import org.dromara.rpm.domain.vo.RpmNoticeVo;
import org.dromara.rpm.service.IRpmNoticeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * RPM 公告管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/notice")
public class RpmNoticeController extends BaseController {

    private final IRpmNoticeService noticeService;

    @SaCheckPermission("rpm:notice:list")
    @GetMapping("/list")
    public TableDataInfo<RpmNoticeVo> list(RpmNoticeBo bo, PageQuery pageQuery) {
        return noticeService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:notice:query")
    @GetMapping("/{noticeId}")
    public R<RpmNoticeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long noticeId) {
        return R.ok(noticeService.queryById(noticeId));
    }

    @SaCheckPermission("rpm:notice:add")
    @Log(title = "RPM公告", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmNoticeBo bo) {
        return toAjax(noticeService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:notice:edit")
    @Log(title = "RPM公告", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmNoticeBo bo) {
        return toAjax(noticeService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:notice:remove")
    @Log(title = "RPM公告", businessType = BusinessType.DELETE)
    @DeleteMapping("/{noticeIds}")
    public R<Void> remove(@PathVariable Long[] noticeIds) {
        return toAjax(noticeService.deleteWithValidByIds(Arrays.asList(noticeIds)));
    }

    @SaCheckPermission("rpm:notice:publish")
    @Log(title = "RPM公告发布", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/publish/{noticeId}")
    public R<Void> publish(@NotNull @PathVariable Long noticeId) {
        return toAjax(noticeService.publish(noticeId));
    }

    @SaCheckPermission("rpm:notice:publish")
    @Log(title = "RPM公告关闭", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/close/{noticeId}")
    public R<Void> close(@NotNull @PathVariable Long noticeId) {
        return toAjax(noticeService.close(noticeId));
    }
}
