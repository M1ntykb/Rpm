package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmMessageChannelDispatchResultVo;
import org.dromara.rpm.domain.vo.RpmMessageChannelStatusVo;
import org.dromara.rpm.message.RpmMessageDispatchService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * RPM 消息通道（月度填报提醒联调/运维）。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/message")
public class RpmMessageController extends BaseController {

    private static final DateTimeFormatter TEST_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RpmMessageDispatchService messageDispatchService;

    /**
     * 查询已注册通道及月度填报提醒配置状态。
     */
    @SaCheckPermission("rpm:message:channel:query")
    @GetMapping("/channel/status")
    public R<List<RpmMessageChannelStatusVo>> channelStatus() {
        return R.ok(messageDispatchService.listPeriodRemindChannelStatuses());
    }

    /**
     * 向当前登录用户投递一条测试提醒（不写入 remind_log，不触发 scheduler 扫描）。
     */
    @SaCheckPermission("rpm:message:channel:test")
    @Log(title = "RPM消息通道", businessType = BusinessType.OTHER)
    @PostMapping("/periodRemind/test")
    public R<List<RpmMessageChannelDispatchResultVo>> testPeriodRemind() {
        Long userId = LoginHelper.getUserId();
        String message = "[联调测试] 月度填报提醒通道自检，时间="
            + LocalDateTime.now().format(TEST_TIME_FMT)
            + "\n跳转：/rpm/periodRecord";
        List<RpmMessageChannelDispatchResultVo> results =
            messageDispatchService.dispatchPeriodRemindWithResults(List.of(userId), message);
        return R.ok(results);
    }
}
