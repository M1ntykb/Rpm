package org.dromara.rpm.service.support.applyform.ocr.unlimited;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.net.OutboundUrlGuard;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unlimited-OCR SGLang/vLLM OpenAI 兼容 HTTP 客户端。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rpm.apply-form.ocr-unlimited", name = "enabled", havingValue = "true")
public class RpmApplyFormUnlimitedOcrClient {

    private static final String BACKEND_VLLM = "vllm";

    private final RpmApplyFormOcrProperties ocrProperties;

    private volatile Boolean healthy;

    public boolean isHealthy() {
        if (healthy != null) {
            return healthy;
        }
        synchronized (this) {
            if (healthy != null) {
                return healthy;
            }
            RpmApplyFormOcrProperties.Unlimited cfg = ocrProperties.getOcrUnlimited();
            if (StringUtils.isBlank(cfg.getBaseUrl())) {
                healthy = false;
                return false;
            }
            try {
                assertBaseUrlSafe(cfg);
                String url = trimTrailingSlash(cfg.getBaseUrl()) + cfg.getHealthPath();
                HttpResponse resp = HttpRequest.get(url).timeout(5_000).execute();
                healthy = resp.isOk();
                if (!healthy) {
                    String modelsUrl = trimTrailingSlash(cfg.getBaseUrl()) + "/v1/models";
                    HttpResponse modelsResp = HttpRequest.get(modelsUrl).timeout(5_000).execute();
                    healthy = modelsResp.isOk();
                }
            } catch (Exception ex) {
                log.warn("Unlimited-OCR health check failed: {}", ex.getMessage());
                healthy = false;
            }
        }
        return healthy;
    }

    public void resetHealthCache() {
        healthy = null;
    }

    /**
     * 多页 PDF 一次请求（vLLM 非流式 / SGLang SSE 流式）。
     */
    public String inferMultiPage(List<String> pageImagesBase64, List<String> mimeTypes) {
        RpmApplyFormOcrProperties.Unlimited cfg = ocrProperties.getOcrUnlimited();
        if (pageImagesBase64 == null || pageImagesBase64.isEmpty()) {
            return "";
        }
        if (isVllmBackend(cfg)) {
            return inferMultiPageVllm(pageImagesBase64, mimeTypes, cfg);
        }
        return inferMultiPageSglang(pageImagesBase64, mimeTypes, cfg);
    }

    private String inferMultiPageVllm(
        List<String> pageImagesBase64, List<String> mimeTypes, RpmApplyFormOcrProperties.Unlimited cfg) {
        assertBaseUrlSafe(cfg);
        List<Map<String, Object>> content = buildContent(pageImagesBase64, mimeTypes, resolvePrompt(cfg));
        Map<String, Object> payload = buildVllmPayload(content, cfg);
        String url = trimTrailingSlash(cfg.getBaseUrl()) + "/v1/chat/completions";
        long timeoutMs = cfg.getRequestTimeoutMs() > 0 ? cfg.getRequestTimeoutMs() : 1_200_000L;
        try (HttpResponse resp = HttpRequest.post(url)
            .header("Content-Type", "application/json")
            .body(JSONUtil.toJsonStr(payload))
            .timeout((int) Math.min(timeoutMs, Integer.MAX_VALUE))
            .execute()) {
            if (!resp.isOk()) {
                resetHealthCache();
                throw new IllegalStateException("Unlimited-OCR vLLM HTTP " + resp.getStatus() + ": "
                    + StringUtils.substring(resp.body(), 0, 300));
            }
            return extractMessageContent(resp.body());
        } catch (Exception ex) {
            resetHealthCache();
            throw new IllegalStateException("Unlimited-OCR vLLM request failed: " + ex.getMessage(), ex);
        }
    }

    private String inferMultiPageSglang(
        List<String> pageImagesBase64, List<String> mimeTypes, RpmApplyFormOcrProperties.Unlimited cfg) {
        assertBaseUrlSafe(cfg);
        List<Map<String, Object>> content = buildContent(pageImagesBase64, mimeTypes, resolvePrompt(cfg));
        Map<String, Object> payload = buildSglangPayload(content, cfg);
        String url = trimTrailingSlash(cfg.getBaseUrl()) + "/v1/chat/completions";
        long timeoutMs = cfg.getRequestTimeoutMs() > 0 ? cfg.getRequestTimeoutMs() : 1_200_000L;

        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofMillis(timeoutMs))
            .header("Content-Type", "application/json")
            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                JSONUtil.toJsonStr(payload), StandardCharsets.UTF_8))
            .build();

        StringBuilder aggregated = new StringBuilder();
        try {
            client.send(request, BodyHandlers.ofLines()).body().forEach(line -> appendSseDelta(line, aggregated));
        } catch (Exception ex) {
            resetHealthCache();
            throw new IllegalStateException("Unlimited-OCR SGLang request failed: " + ex.getMessage(), ex);
        }
        return aggregated.toString();
    }

    private static boolean isVllmBackend(RpmApplyFormOcrProperties.Unlimited cfg) {
        String backend = cfg.getBackend() == null ? BACKEND_VLLM : cfg.getBackend().trim().toLowerCase();
        return BACKEND_VLLM.equals(backend);
    }

    private static String resolvePrompt(RpmApplyFormOcrProperties.Unlimited cfg) {
        String prompt = StringUtils.blankToDefault(cfg.getPrompt(), "<image>Multi page parsing.");
        if (isVllmBackend(cfg) && !prompt.contains("<image>")) {
            return "<image>" + prompt;
        }
        return prompt;
    }

    private static List<Map<String, Object>> buildContent(
        List<String> pageImagesBase64, List<String> mimeTypes, String prompt) {
        List<Map<String, Object>> content = new ArrayList<>();
        content.add(Map.of("type", "text", "text", prompt));
        for (int i = 0; i < pageImagesBase64.size(); i++) {
            String mime = i < mimeTypes.size() ? mimeTypes.get(i) : "image/png";
            String dataUrl = "data:" + mime + ";base64," + pageImagesBase64.get(i);
            Map<String, Object> imagePart = new LinkedHashMap<>();
            imagePart.put("type", "image_url");
            imagePart.put("image_url", Map.of("url", dataUrl));
            content.add(imagePart);
        }
        return content;
    }

    private static Map<String, Object> buildVllmPayload(
        List<Map<String, Object>> content, RpmApplyFormOcrProperties.Unlimited cfg) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", cfg.getModel());
        payload.put("messages", List.of(Map.of("role", "user", "content", content)));
        payload.put("temperature", 0);
        payload.put("max_tokens", cfg.getMaxTokens() > 0 ? cfg.getMaxTokens() : 32768);
        payload.put("stream", false);
        Map<String, Object> extraBody = new LinkedHashMap<>();
        extraBody.put("skip_special_tokens", false);
        extraBody.put("vllm_xargs", Map.of(
            "ngram_size", cfg.getNgramSize(),
            "window_size", cfg.getNgramWindow()));
        payload.put("extra_body", extraBody);
        return payload;
    }

    private static Map<String, Object> buildSglangPayload(
        List<Map<String, Object>> content, RpmApplyFormOcrProperties.Unlimited cfg) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", cfg.getModel());
        payload.put("messages", List.of(Map.of("role", "user", "content", content)));
        payload.put("temperature", 0);
        payload.put("skip_special_tokens", false);
        payload.put("stream", true);
        payload.put("images_config", Map.of("image_mode", cfg.getImageMode()));
        payload.put("custom_params", Map.of(
            "ngram_size", cfg.getNgramSize(),
            "window_size", cfg.getNgramWindow()));
        return payload;
    }

    private static String extractMessageContent(String body) {
        if (StringUtils.isBlank(body)) {
            return "";
        }
        JSONObject root = JSONUtil.parseObj(body);
        if (root == null || !root.containsKey("choices")) {
            return body;
        }
        JSONObject choice = root.getJSONArray("choices").getJSONObject(0);
        if (choice == null) {
            return "";
        }
        JSONObject message = choice.getJSONObject("message");
        if (message != null && message.containsKey("content")) {
            return message.getStr("content", "");
        }
        JSONObject delta = choice.getJSONObject("delta");
        if (delta != null && delta.containsKey("content")) {
            return delta.getStr("content", "");
        }
        return "";
    }

    private static void appendSseDelta(String line, StringBuilder out) {
        if (StringUtils.isBlank(line) || !line.startsWith("data:")) {
            return;
        }
        String data = line.substring(line.indexOf(':') + 1).trim();
        if ("[DONE]".equals(data)) {
            return;
        }
        appendJsonContent(data, out);
    }

    private static void appendJsonContent(String json, StringBuilder out) {
        try {
            JSONObject event = JSONUtil.parseObj(json);
            if (event == null || !event.containsKey("choices")) {
                return;
            }
            JSONObject choice = event.getJSONArray("choices").getJSONObject(0);
            if (choice == null) {
                return;
            }
            JSONObject delta = choice.getJSONObject("delta");
            if (delta != null && delta.containsKey("content")) {
                out.append(delta.getStr("content", ""));
                return;
            }
            JSONObject message = choice.getJSONObject("message");
            if (message != null && message.containsKey("content")) {
                out.append(message.getStr("content", ""));
            }
        } catch (Exception ignored) {
            // 非 JSON 行忽略
        }
    }

    private static String trimTrailingSlash(String baseUrl) {
        if (baseUrl == null) {
            return "";
        }
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * SSRF 防护：出站前校验 baseUrl（默认允许本机/内网侧车，链路本地与云元数据地址一律拒绝）。
     */
    private static void assertBaseUrlSafe(RpmApplyFormOcrProperties.Unlimited cfg) {
        OutboundUrlGuard.assertSafe(cfg.getBaseUrl(),
            new OutboundUrlGuard.Policy(false, cfg.isAllowLoopback(), cfg.isAllowPrivateNetwork()));
    }
}
