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
