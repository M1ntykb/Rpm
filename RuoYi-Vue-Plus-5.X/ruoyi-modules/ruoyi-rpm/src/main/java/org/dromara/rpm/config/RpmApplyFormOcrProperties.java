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
        /** 成员表区域二次 OCR（首页裁剪 + 更高 DPI） */
        private boolean memberRegionEnabled = true;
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
