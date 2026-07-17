package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 发票识别配置（本地解析为主，外部 API 可选）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.invoice")
public class RpmInvoiceProperties {

    /** 是否启用 OCR（复用申报表引擎） */
    private boolean ocrEnabled = true;

    /** OCR 最大页数 */
    private int ocrMaxPages = 3;

    private External external = new External();

    @Data
    public static class External {
        /** 是否调用外部电子发票解析 API（税中网等）；默认关闭 */
        private boolean enabled = false;
        /** 接口基址，如 https://fpcy.taxchina.cn */
        private String baseUrl = "";
        /** 解析路径 */
        private String parsePath = "";
        private String appKey = "";
        private String appSecret = "";
        private int connectTimeoutMs = 5000;
        private int readTimeoutMs = 30000;
    }
}
