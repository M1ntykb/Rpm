package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * RPM 消息通道配置（{@code rpm.message.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.message")
public class RpmMessageProperties {

    private PeriodRemind periodRemind = new PeriodRemind();

    private Announcement announcement = new Announcement();

    private MilestoneRemind milestoneRemind = new MilestoneRemind();

    private Webhook webhook = new Webhook();

    @Data
    public static class PeriodRemind {
        /** 月度填报提醒启用的通道，如 SSE,LOG,WEBHOOK */
        private List<String> channels = new ArrayList<>(List.of("SSE"));
    }

    @Data
    public static class Announcement {
        private List<String> channels = new ArrayList<>(List.of("SSE"));
    }

    @Data
    public static class MilestoneRemind {
        private List<String> channels = new ArrayList<>(List.of("SSE"));
    }

    @Data
    public static class Webhook {
        private boolean enabled = false;
        private String url = "";
        /** 可选 HMAC-SHA256 签名密钥，非空时在请求头附加 X-Rpm-Signature */
        private String secret = "";
        /** HTTP 超时毫秒 */
        private int timeoutMs = 5000;
    }
}
