package org.dromara.rpm.service.support.applyform;

import java.awt.image.BufferedImage;

/** 申报表 PDF 页面裁剪（成员表区域）。 */
final class RpmApplyFormMemberRegionCropper {

    private RpmApplyFormMemberRegionCropper() {
    }

    /**
     * 按页面高度比例裁剪（0=顶，1=底）。
     */
    static BufferedImage cropByHeightRatio(BufferedImage source, float topRatio, float bottomRatio) {
        if (source == null) {
            return null;
        }
        float top = clamp(topRatio, 0f, 1f);
        float bottom = clamp(bottomRatio, 0f, 1f);
        if (bottom <= top) {
            bottom = Math.min(1f, top + 0.1f);
        }
        int y0 = Math.round(source.getHeight() * top);
        int y1 = Math.round(source.getHeight() * bottom);
        int h = Math.max(1, y1 - y0);
        return source.getSubimage(0, y0, source.getWidth(), h);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
