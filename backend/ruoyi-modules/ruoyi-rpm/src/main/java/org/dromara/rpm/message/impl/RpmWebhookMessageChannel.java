package org.dromara.rpm.message.impl;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.net.OutboundUrlGuard;
import org.dromara.rpm.config.RpmMessageProperties;
import org.dromara.rpm.message.RpmMessageChannel;
import org.dromara.rpm.message.RpmMessageChannelType;
import org.dromara.rpm.message.RpmMessageDispatchRequest;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Webhook HTTP 通道（云之家 / 自建网关占位）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RpmWebhookMessageChannel implements RpmMessageChannel {

    private final RpmMessageProperties messageProperties;

    @Override
    public RpmMessageChannelType type() {
        return RpmMessageChannelType.WEBHOOK;
    }

    @Override
    public boolean isAvailable() {
        RpmMessageProperties.Webhook webhook = messageProperties.getWebhook();
        return webhook.isEnabled() && StringUtils.isNotBlank(webhook.getUrl());
    }

    @Override
    public String unavailableReason() {
        RpmMessageProperties.Webhook webhook = messageProperties.getWebhook();
        if (!webhook.isEnabled()) {
            return "Webhook 未启用（rpm.message.webhook.enabled=false）";
        }
        if (StringUtils.isBlank(webhook.getUrl())) {
            return "Webhook URL 未配置";
        }
        return null;
    }

    @Override
    public void send(RpmMessageDispatchRequest request) {
        RpmMessageProperties.Webhook webhook = messageProperties.getWebhook();
        // SSRF 防护：发送前校验目标 URL（协议/环回/私网/链路本地）
        OutboundUrlGuard.assertSafe(webhook.getUrl(),
            new OutboundUrlGuard.Policy(webhook.isRequireHttps(), webhook.isAllowLoopback(), webhook.isAllowPrivateNetwork()));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bizType", request.getBizType());
        body.put("subject", request.getSubject());
        body.put("message", request.getMessage());
        body.put("userIds", request.getUserIds());
        String json = JSONUtil.toJsonStr(body);
        HttpRequest httpRequest = HttpRequest.post(webhook.getUrl())
            .timeout(webhook.getTimeoutMs())
            .body(json)
            .contentType("application/json;charset=UTF-8");
        if (StringUtils.isNotBlank(webhook.getSecret())) {
            httpRequest.header("X-Rpm-Signature", buildSignature(webhook.getSecret(), json));
        }
        try (HttpResponse response = httpRequest.execute()) {
            if (!response.isOk()) {
                log.warn("[rpm-msg:WEBHOOK] non-2xx status={} body={}", response.getStatus(), response.body());
            }
        } catch (Exception ex) {
            log.error("[rpm-msg:WEBHOOK] post failed url={} error={}", webhook.getUrl(), ex.getMessage());
            throw ex;
        }
    }

    public static String buildSignature(String secret, String body) {
        cn.hutool.crypto.digest.HMac hmac = new cn.hutool.crypto.digest.HMac(
            cn.hutool.crypto.digest.HmacAlgorithm.HmacSHA256,
            secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "sha256=" + hmac.digestHex(body);
    }
}
