package org.dromara.web.listener;

import cn.dev33.satoken.listener.SaTokenListener;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.convert.Convert;
import cn.hutool.http.useragent.UserAgent;
import cn.hutool.http.useragent.UserAgentUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.CacheConstants;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.domain.dto.UserOnlineDTO;
import org.dromara.common.core.enums.DeviceType;
import org.dromara.common.core.utils.MessageUtils;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.ip.AddressUtils;
import org.dromara.common.log.event.LogininforEvent;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.web.service.SysLoginService;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 用户行为 侦听器的实现
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Component
@Slf4j
public class UserActionListener implements SaTokenListener {

    private final SysLoginService loginService;

    /**
     * 每次登录时触发
     */
    @Override
    public void doLogin(String loginType, Object loginId, String tokenValue, SaLoginParameter loginParameter) {
        UserAgent userAgent = UserAgentUtil.parse(ServletUtils.getRequest().getHeader("User-Agent"));
        String ip = ServletUtils.getClientIP();
        UserOnlineDTO dto = new UserOnlineDTO();
        dto.setIpaddr(ip);
        dto.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        dto.setBrowser(userAgent.getBrowser().getName());
        dto.setOs(userAgent.getOs().getName());
        dto.setLoginTime(System.currentTimeMillis());
        dto.setTokenId(tokenValue);
        String username = (String) loginParameter.getExtra(LoginHelper.USER_NAME_KEY);
        String tenantId = (String) loginParameter.getExtra(LoginHelper.TENANT_KEY);
        dto.setUserName(username);
        dto.setClientKey((String) loginParameter.getExtra(LoginHelper.CLIENT_KEY));
        // sys_client.deviceType 是按客户端配置静态判定的（PC web client 永远是 pc），
        // 手机浏览器走同一 client 时会被误判为 PC。这里按 User-Agent 的 OS 覆盖：
        // 仅当原值为 pc 且 UA 识别为移动端 OS 时，改为字典 sys_device_type 的 android / ios。
        // 注意：字典取值为 pc / android / ios / xcx，没有 app，因此不能映射成 APP.getDevice()。
        // xcx（小程序）client 不覆盖，避免微信内置浏览器走小程序 client 时被改写。
        String rawDeviceType = loginParameter.getDeviceType();
        if (DeviceType.PC.getDevice().equalsIgnoreCase(rawDeviceType)) {
            String mobileDevice = DeviceType.dictValueFromUserAgent(userAgent);
            if (mobileDevice != null) {
                rawDeviceType = mobileDevice;
            }
        }
        dto.setDeviceType(rawDeviceType);
        dto.setDeptName((String) loginParameter.getExtra(LoginHelper.DEPT_NAME_KEY));
        TenantHelper.dynamic(tenantId, () -> {
            if(loginParameter.getTimeout() == -1) {
                RedisUtils.setCacheObject(CacheConstants.ONLINE_TOKEN_KEY + tokenValue, dto);
            } else {
                RedisUtils.setCacheObject(CacheConstants.ONLINE_TOKEN_KEY + tokenValue, dto, Duration.ofSeconds(loginParameter.getTimeout()));
            }
        });
        // 记录登录日志
        LogininforEvent logininforEvent = new LogininforEvent();
        logininforEvent.setTenantId(tenantId);
        logininforEvent.setUsername(username);
        logininforEvent.setStatus(Constants.LOGIN_SUCCESS);
        logininforEvent.setMessage(MessageUtils.message("user.login.success"));
        logininforEvent.setRequest(ServletUtils.getRequest());
        SpringUtils.context().publishEvent(logininforEvent);
        // 更新登录信息
        loginService.recordLoginInfo((Long) loginParameter.getExtra(LoginHelper.USER_KEY), ip);
        log.info("user doLogin, userId:{}, token:{}", loginId, maskToken(tokenValue));
    }

    /**
     * 每次注销时触发
     */
    @Override
    public void doLogout(String loginType, Object loginId, String tokenValue) {
        removeOnlineTokenBestEffort(tokenValue);
        log.info("user doLogout, userId:{}, token:{}", loginId, maskToken(tokenValue));
    }

    /**
     * 每次被踢下线时触发
     */
    @Override
    public void doKickout(String loginType, Object loginId, String tokenValue) {
        removeOnlineTokenBestEffort(tokenValue);
        log.info("user doKickout, userId:{}, token:{}", loginId, maskToken(tokenValue));
    }

    /**
     * 每次被顶下线时触发
     */
    @Override
    public void doReplaced(String loginType, Object loginId, String tokenValue) {
        removeOnlineTokenBestEffort(tokenValue);
        log.info("user doReplaced, userId:{}, token:{}", loginId, maskToken(tokenValue));
    }

    /** 日志中的令牌脱敏：仅保留前 8 位用于排查关联，完整令牌不落日志（防日志文件成为会话冒用面）。 */
    private static String maskToken(String tokenValue) {
        if (StringUtils.isBlank(tokenValue) || tokenValue.length() <= 8) {
            return "***";
        }
        return tokenValue.substring(0, 8) + "***";
    }

    /**
     * 清理在线用户缓存。被踢下线/顶下线时可能携带历史 JWT（例如 Redis 中残留其他环境密钥签发的 token），
     * 若 {@link StpUtil#getExtra} 解析失败则仍按 key 直接删除，避免阻塞新登录。
     */
    private void removeOnlineTokenBestEffort(String tokenValue) {
        if (StringUtils.isBlank(tokenValue)) {
            return;
        }
        try {
            String tenantId = Convert.toStr(StpUtil.getExtra(tokenValue, LoginHelper.TENANT_KEY));
            TenantHelper.dynamic(tenantId, () -> RedisUtils.deleteObject(CacheConstants.ONLINE_TOKEN_KEY + tokenValue));
        } catch (Exception e) {
            log.warn("online token cleanup: skip tenant-scoped path, direct delete. reason={}", e.getMessage());
            RedisUtils.deleteObject(CacheConstants.ONLINE_TOKEN_KEY + tokenValue);
        }
    }

    /**
     * 每次被封禁时触发
     */
    @Override
    public void doDisable(String loginType, Object loginId, String service, int level, long disableTime) {
    }

    /**
     * 每次被解封时触发
     */
    @Override
    public void doUntieDisable(String loginType, Object loginId, String service) {
    }

    /**
     * 每次打开二级认证时触发
     */
    @Override
    public void doOpenSafe(String loginType, String tokenValue, String service, long safeTime) {
    }

    /**
     * 每次创建Session时触发
     */
    @Override
    public void doCloseSafe(String loginType, String tokenValue, String service) {
    }

    /**
     * 每次创建Session时触发
     */
    @Override
    public void doCreateSession(String id) {
    }

    /**
     * 每次注销Session时触发
     */
    @Override
    public void doLogoutSession(String id) {
    }

    /**
     * 每次Token续期时触发
     */
    @Override
    public void doRenewTimeout(String loginType, Object loginId, String tokenValue, long timeout) {
    }
}
