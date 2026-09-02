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

    private BudgetWarn budgetWarn = new BudgetWarn();

    private ApprovalUrge approvalUrge = new ApprovalUrge();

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
    public static class BudgetWarn {
        /** 预算执行预警启用的通道，如 SSE,LOG,WEBHOOK */
        private List<String> channels = new ArrayList<>(List.of("SSE"));
    }

    @Data
    public static class ApprovalUrge {
        /** 审批超时催办启用的通道，如 SSE,LOG,WEBHOOK */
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
        /** SSRF 防护：是否仅允许 HTTPS（默认 true；内网网关联调可临时关闭） */
        private boolean requireHttps = true;
        /** SSRF 防护：是否允许私网地址目标（默认 false；企业内网网关场景可开启，链路本地/云元数据仍禁止） */
        private boolean allowPrivateNetwork = false;
        /** SSRF 防护：是否允许环回地址目标（默认 false；仅本机联调开启） */
        private boolean allowLoopback = false;
    }
}
