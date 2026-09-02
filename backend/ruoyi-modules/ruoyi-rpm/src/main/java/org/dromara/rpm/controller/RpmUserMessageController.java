package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmUserMessageBo;
import org.dromara.rpm.domain.vo.RpmUserMessageVo;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * RPM 我的消息（站内信收件箱）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/message/inbox")
public class RpmUserMessageController extends BaseController {

    private final IRpmUserMessageService userMessageService;

    @SaCheckPermission("rpm:message:list")
    @GetMapping("/list")
    public TableDataInfo<RpmUserMessageVo> list(RpmUserMessageBo bo, PageQuery pageQuery) {
        return userMessageService.queryMyPage(bo, pageQuery);
    }

    @SaCheckPermission("rpm:message:list")
    @GetMapping("/unreadCount")
    public R<Long> unreadCount() {
        return R.ok(userMessageService.countMyUnread());
    }

    @SaCheckPermission("rpm:message:read")
    @PutMapping("/read/{messageId}")
    public R<Void> markRead(@NotNull @PathVariable Long messageId) {
        return toAjax(userMessageService.markRead(messageId));
    }

    @SaCheckPermission("rpm:message:read")
    @PutMapping("/readAll")
    public R<Void> markAllRead() {
        return toAjax(userMessageService.markAllRead());
    }

    @SaCheckPermission("rpm:message:read")
    @DeleteMapping("/clear")
    public R<Void> clearMy() {
        return toAjax(userMessageService.clearMyMessages());
    }
}
