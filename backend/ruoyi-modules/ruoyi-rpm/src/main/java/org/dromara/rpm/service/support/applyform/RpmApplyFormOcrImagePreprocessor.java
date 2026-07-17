package org.dromara.rpm.service.support.applyform;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;

/** 成员区裁剪图 OCR 前预处理：灰度 + 对比度增强，减轻扫描底纹噪声。 */
final class RpmApplyFormOcrImagePreprocessor {

    private RpmApplyFormOcrImagePreprocessor() {
    }

    static BufferedImage forMemberRegion(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage gray = toGrayscale(source);
        BufferedImage contrast = enhanceContrast(gray, 1.45f, 14f);
        return sharpenLight(contrast);
    }

    private static BufferedImage toGrayscale(BufferedImage src) {
        BufferedImage gray = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return gray;
    }

    private static BufferedImage enhanceContrast(BufferedImage src, float scale, float offset) {
        RescaleOp op = new RescaleOp(new float[] {scale}, new float[] {offset}, null);
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        op.filter(src, out);
        return out;
    }

    /** 3x3 轻度锐化，提升成员表细线字体边缘。 */
    private static BufferedImage sharpenLight(BufferedImage src) {
        float[] kernel = {
            0f, -0.5f, 0f,
            -0.5f, 3f, -0.5f,
            0f, -0.5f, 0f
        };
        java.awt.image.ConvolveOp op = new java.awt.image.ConvolveOp(
            new java.awt.image.Kernel(3, 3, kernel),
            java.awt.image.ConvolveOp.EDGE_NO_OP,
            null);
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        op.filter(src, out);
        return out;
    }
}
