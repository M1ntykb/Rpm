package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 申报表 OCR 配置（{@code rpm.apply-form.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.apply-form")
public class RpmApplyFormOcrProperties {

    /**
     * OCR 引擎选择：tesseract | unlimited | composite。
     * composite = Unlimited 可用则优先，否则 Tesseract。
     */
    private String ocrEngine = "tesseract";

    /** 扫描 PDF 是否在文本层不足时尝试 OCR */
    private boolean ocrEnabled = false;

    /**
     * 申报表解析异步化灰度开关（方案 A）。
     * <p>false（默认）= 走同步 {@code parseFromOss}（受 Semaphore(2) 限流）；
     * true = 前端走 {@code /parseTask} 提交 + 轮询。
     * <p>上线后建议先按租户/角色灰度，确认线程池与任务表稳定后再全量开启。
     */
    private boolean asyncEnabled = false;

    /** 成员数量建议上限（高难项目一般不超过 10 人；超出时写入 parseNotes 提示） */
    private int maxMembersHint = 10;

    /** 扩展「在项目中作用」词表（与默认词表合并，最长优先匹配） */
    private List<String> memberProjectRoles = List.of();

    /** 扩展学历词表 */
    private List<String> memberEducations = List.of();

    /** 扩展职称词表 */
    private List<String> memberTitles = List.of();

    /** 扩展职务词表 */
    private List<String> memberPositions = List.of();

    private Tesseract ocrTesseract = new Tesseract();

    private Unlimited ocrUnlimited = new Unlimited();

    private OcrCache ocrCache = new OcrCache();

    @Data
    public static class OcrCache {
        /** 是否启用 Redis 结果缓存（同步与异步均生效） */
        private boolean enabled = true;
        /** 引擎/模型版本号；升级 tessdata 或 Unlimited 模型后递增使旧缓存失效 */
        private String engineVersion = "v1";
        /** 缓存 TTL（天） */
        private int ttlDays = 7;
    }

    @Data
    public static class Unlimited {
        /** 启用 Unlimited-OCR HTTP 侧车实现 */
        private boolean enabled = false;
        /** 侧车类型：vllm（GPU Docker 推荐）| sglang */
        private String backend = "vllm";
        /** vLLM Docker 映射后默认 http://127.0.0.1:10000；SGLang 原生端口亦为 10000 */
        private String baseUrl = "http://127.0.0.1:10000";
        /** SSRF 防护：是否允许 baseUrl 指向私网地址（默认 true，自建推理服务通常部署内网；链路本地/云元数据仍禁止） */
        private boolean allowPrivateNetwork = true;
        /** SSRF 防护：是否允许 baseUrl 指向环回地址（默认 true，本机 Docker 侧车场景；生产独立部署可收紧为 false） */
        private boolean allowLoopback = true;
        /** vLLM 侧车模型 ID 通常为 baidu/Unlimited-OCR；SGLang 为 Unlimited-OCR */
        private String model = "baidu/Unlimited-OCR";
        /** vLLM 要求 prompt 含字面量 {@code <image>} 前缀 */
        private String prompt = "<image>Multi page parsing.";
        private int pdfDpi = 300;
        /** SGLang 多页 PDF 须用 base；vLLM 多页自动 non-crop */
        private String imageMode = "base";
        private long requestTimeoutMs = 1_200_000L;
        private String healthPath = "/health";
        private int ngramSize = 35;
        /** 多页 PDF 推荐 1024；单页可用 128 */
        private int ngramWindow = 1024;
        private int maxPages = 15;
        private int maxTokens = 32768;
    }

    @Data
    public static class Tesseract {
        /** 启用 Tess4j 实现（与 Stub 互斥） */
        private boolean enabled = false;
        /**
         * tessdata 目录；{@code auto} 或空则自动探测（Windows 默认安装路径 / 环境变量 / 项目 script/tessdata）。
         */
        private String datapath = "auto";
        private String language = "chi_sim+eng";
        private int dpi = 200;
        private int maxPages = 15;
        /** Tesseract PSM，申报表推荐 3（全自动）或 6（单块文本） */
        private int pageSegMode = 3;
        /** 成员表区域二次 OCR（首页裁剪 + 更高 DPI） */
        private boolean memberRegionEnabled = true;
        /** true=仅当全文 OCR 成员不足或锚点缺失时才跑 member-region（减少双 OCR 耗时） */
        private boolean memberRegionFallbackOnly = true;
        /** member-region-fallback-only 时，成员数低于该阈值才触发二次 OCR */
        private int memberRegionFallbackMinMembers = 4;
        private int memberRegionDpi = 450;
        /** 成员表所在页（0-based；华北有色 8 页样表成员区在第 4 页≈index 3） */
        private int memberRegionPage = 3;
        /** 裁剪高度比例 [top, bottom)；page=3 时约 0.42–0.92 */
        private float memberRegionTopRatio = 0.42f;
        private float memberRegionBottomRatio = 0.92f;
        /** 成员区 OCR PSM，推荐 4（单列）或 6 */
        private int memberRegionPageSegMode = 4;
    }
}
