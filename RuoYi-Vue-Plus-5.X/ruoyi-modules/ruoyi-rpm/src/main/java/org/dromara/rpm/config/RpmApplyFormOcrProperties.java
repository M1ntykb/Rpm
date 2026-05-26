package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 申报表 OCR 配置（{@code rpm.apply-form.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.apply-form")
public class RpmApplyFormOcrProperties {

    /** 扫描 PDF 是否在文本层不足时尝试 OCR */
    private boolean ocrEnabled = false;

    private Tesseract ocrTesseract = new Tesseract();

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
    }
}
