package org.dromara.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.exception.NotLoginException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.domain.model.LoginBody;
import org.dromara.common.core.domain.model.ForgotPasswordBody;
import org.dromara.common.core.domain.model.RegisterBody;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.*;
import org.dromara.common.encrypt.annotation.ApiEncrypt;
import org.dromara.common.encrypt.utils.EncryptUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.ratelimiter.annotation.RateLimiter;
import org.dromara.common.ratelimiter.enums.LimitType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.sse.dto.SseMessageDto;
import org.dromara.common.sse.utils.SseMessageUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.system.domain.bo.SysTenantBo;
import org.dromara.system.domain.vo.SysClientVo;
import org.dromara.system.domain.vo.SysTenantVo;
import org.dromara.system.service.ISysClientService;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysTenantService;
import org.dromara.web.domain.vo.LoginTenantVo;
import org.dromara.web.domain.vo.LoginVo;
import org.dromara.web.domain.vo.TenantListVo;
import org.dromara.web.service.IAuthStrategy;
import org.dromara.web.service.SysLoginService;
import org.dromara.web.service.SysRegisterService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 认证
 *
 * @author Lion Li
 */
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String SESSION_MODE_HEADER = "X-Session-Mode";
    private static final String COOKIE_SESSION_MODE = "cookie";

    private final SysLoginService loginService;
    private final SysRegisterService registerService;
    private final ISysConfigService configService;
    private final ISysTenantService tenantService;
    private final ISysClientService clientService;
    private final ScheduledExecutorService scheduledExecutorService;
    @Value("${api-decrypt.headerFlag:encrypt-key}")
    private String apiDecryptHeaderFlag;
    @Value("${api-decrypt.privateKey:}")
    private String apiDecryptPrivateKey;
    /**
     * 租户列表是否允许依据 Referer 头解析域名过滤。
     * Referer 可被非浏览器客户端任意伪造，仅本地 hosts 虚拟域名调试时在 dev profile 开启。
     */
    @Value("${security.tenant-list-referer-enabled:false}")
    private boolean tenantListRefererEnabled;


    /**
     * 登录方法
     *
     * @param body 登录信息
     * @return 结果
     */
    @ApiEncrypt
    @PostMapping("/login")
    public R<LoginVo> login(@RequestBody String body, HttpServletRequest request) {
        String normalizedBody = normalizeLoginBody(body, request);
        LoginBody loginBody = JsonUtils.parseObject(normalizedBody, LoginBody.class);
        ValidatorUtils.validate(loginBody);
        // 授权类型和客户端id
        String clientId = loginBody.getClientId();
        String grantType = loginBody.getGrantType();
        SysClientVo client = clientService.queryByClientId(clientId);
        // 查询不到 client 或 client 内不包含 grantType
        if (ObjectUtil.isNull(client) || !StringUtils.contains(client.getGrantType(), grantType)) {
            log.info("客户端id: {} 认证类型：{} 异常!.", clientId, grantType);
            return R.fail(MessageUtils.message("auth.grant.type.error"));
        } else if (!SystemConstants.NORMAL.equals(client.getStatus())) {
            return R.fail(MessageUtils.message("auth.grant.type.blocked"));
        }
        // 校验租户
        loginService.checkTenant(loginBody.getTenantId());
        // 登录
        LoginVo loginVo = IAuthStrategy.login(normalizedBody, client, grantType);
        // Web SPA 使用 HttpOnly Cookie，不将可被 JavaScript 读取的访问/刷新令牌放入响应体；
        // 未声明 Cookie 模式的移动端、第三方客户端仍保留原有响应契约。
        if (COOKIE_SESSION_MODE.equalsIgnoreCase(request.getHeader(SESSION_MODE_HEADER))) {
            loginVo.setAccessToken(null);
            loginVo.setRefreshToken(null);
        }

        Long userId = LoginHelper.getUserId();
        scheduledExecutorService.schedule(() -> {
            SseMessageDto dto = new SseMessageDto();
            dto.setMessage(DateUtils.getTodayHour(new Date()) + "好，欢迎登录科研项目管理系统");
            dto.setUserIds(List.of(userId));
            SseMessageUtils.publishMessage(dto);
        }, 5, TimeUnit.SECONDS);
        return R.ok(loginVo);
    }

    /**
     * 兼容 dev 环境关闭全局解密时的登录请求:
     * - 明文 JSON: 直接透传
     * - 加密 body + encrypt-key: 在登录入口手工解密后透传
     */
    private String normalizeLoginBody(String body, HttpServletRequest request) {
        if (StringUtils.isBlank(body)) {
            throw new ServiceException("登录请求体不能为空");
        }
        String trimmedBody = body.trim();
        if (trimmedBody.startsWith("{")) {
            return trimmedBody;
        }
        String headerFlag = StringUtils.blankToDefault(apiDecryptHeaderFlag, "encrypt-key");
        String encryptedAes = request.getHeader(headerFlag);
        if (StringUtils.isBlank(encryptedAes)) {
            throw new ServiceException("登录请求格式错误，请检查前端加密配置");
        }
        if (StringUtils.isBlank(apiDecryptPrivateKey)) {
            throw new ServiceException("登录请求解密失败，请检查后端 api-decrypt.privateKey 配置");
        }
        try {
            String decryptedAes = EncryptUtils.decryptByRsa(encryptedAes, apiDecryptPrivateKey);
            String aesPassword = EncryptUtils.decryptByBase64(decryptedAes);
            // AES/CBC（payload = Base64(IV||密文)，协议 v2 替代 ECB）
            return EncryptUtils.decryptByAesCbc(trimmedBody, aesPassword);
        } catch (Exception e) {
            log.warn("登录请求体解密失败, headerFlag={}", headerFlag, e);
            throw new ServiceException("登录请求解密失败，请检查前后端加密配置是否一致");
        }
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public R<Void> logout() {
        loginService.logout();
        return R.ok("退出成功");
    }

    /**
     * 用户注册
     */
    @ApiEncrypt
    @PostMapping("/register")
    public R<Void> register(@Validated @RequestBody RegisterBody user) {
        if (!configService.selectRegisterEnabled(user.getTenantId())) {
            return R.fail("当前系统没有开启注册功能！");
        }
        registerService.register(user);
        return R.ok();
    }

    /**
     * 忘记密码重置
     */
    @ApiEncrypt
    @RateLimiter(time = 60, count = 10, limitType = LimitType.IP)
    @PostMapping("/forgotPassword")
    public R<Void> forgotPassword(@Validated @RequestBody ForgotPasswordBody body) {
        registerService.resetPassword(body);
        return R.ok("密码重置成功，请使用新密码登录");
    }

    /**
     * 查询当前租户是否开启注册
     */
    @GetMapping("/register/enabled")
    public R<Boolean> registerEnabled(@RequestParam(value = "tenantId", required = false) String tenantId) {
        String targetTenantId = StringUtils.blankToDefault(tenantId, "000000");
        return R.ok(configService.selectRegisterEnabled(targetTenantId));
    }

    /**
     * 登录页面租户下拉框
     *
     * @return 租户列表
     */
    @RateLimiter(time = 60, count = 20, limitType = LimitType.IP)
    @GetMapping("/tenant/list")
    public R<LoginTenantVo> tenantList(HttpServletRequest request) throws Exception {
        // 返回对象
        LoginTenantVo result = new LoginTenantVo();
        boolean enable = TenantHelper.isEnable();
        result.setTenantEnabled(enable);
        // 如果未开启租户这直接返回
        if (!enable) {
            return R.ok(result);
        }

        List<SysTenantVo> tenantList = tenantService.queryList(new SysTenantBo());
        List<TenantListVo> voList = MapstructUtils.convert(tenantList, TenantListVo.class);
        try {
            // 如果只超管返回所有租户
            if (LoginHelper.isSuperAdmin()) {
                result.setVoList(voList);
                return R.ok(result);
            }
        } catch (NotLoginException ignored) {
        }

        // 获取域名：默认仅信任服务端可确认的 Host；Referer 头可被非浏览器客户端伪造，
        // 仅在 dev profile 通过 security.tenant-list-referer-enabled=true 开启本地 hosts 调试兼容
        String hostCandidate = null;
        if (tenantListRefererEnabled) {
            String referer = request.getHeader("referer");
            if (StringUtils.isNotBlank(referer)) {
                // 这里从referer中取值是为了本地使用hosts添加虚拟域名，方便本地环境调试
                hostCandidate = referer.split("//")[1].split("/")[0];
            }
        }
        final String host = StringUtils.isNotBlank(hostCandidate)
            ? hostCandidate
            : new URL(request.getRequestURL().toString()).getHost();
        // 根据域名进行筛选
        List<TenantListVo> list = StreamUtils.filter(voList, vo ->
            StringUtils.equalsIgnoreCase(vo.getDomain(), host));
        result.setVoList(CollUtil.isNotEmpty(list) ? list : voList);
        return R.ok(result);
    }

}
