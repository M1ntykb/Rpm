package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class RpmOssUploadGuardsTest {

    private static MockMultipartFile file(String fileName, byte[] content) {
        return new MockMultipartFile("file", fileName, "application/octet-stream", content);
    }

    @Test
    void shouldAcceptMatchingMagicBytes() {
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.pdf", new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x37})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.jpg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.docx", new byte[]{0x50, 0x4B, 0x03, 0x04, 0x14, 0x00})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.doc", new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.rar", new byte[]{0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00})));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.7z", new byte[]{0x37, 0x7A, (byte) 0xBC, (byte) 0xAF, 0x27, 0x1C})));
        // webp: RIFF....WEBP
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.webp", new byte[]{0x52, 0x49, 0x46, 0x46, 0x24, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50})));
    }

    @Test
    void shouldRejectDisguisedContent() {
        // zip 内容伪装 pdf
        assertThrows(ServiceException.class, () -> RpmOssUploadGuards.assertUploadAllowed(
            file("evil.pdf", new byte[]{0x50, 0x4B, 0x03, 0x04})));
        // RIFF 但非 WEBP（如 WAV）伪装 webp
        assertThrows(ServiceException.class, () -> RpmOssUploadGuards.assertUploadAllowed(
            file("evil.webp", new byte[]{0x52, 0x49, 0x46, 0x46, 0x24, 0x00, 0x00, 0x00, 0x57, 0x41, 0x56, 0x45})));
        // 文本内容伪装 png
        assertThrows(ServiceException.class, () -> RpmOssUploadGuards.assertUploadAllowed(
            file("evil.png", "<script>alert(1)</script>".getBytes())));
    }

    @Test
    void shouldValidateXmlLoosely() {
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.xml", "<?xml version=\"1.0\"?><root/>".getBytes())));
        // 带 UTF-8 BOM
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("b.xml", new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 0x3C, 0x72})));
        // 无 BOM 直接根元素
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("c.xml", "<root/>".getBytes())));
        assertThrows(ServiceException.class, () -> RpmOssUploadGuards.assertUploadAllowed(
            file("evil.xml", new byte[]{0x50, 0x4B, 0x03, 0x04})));
    }

    @Test
    void shouldSkipMagicCheckForPlainTextTypes() {
        // txt/csv/md 无可靠签名，任意内容放行（内容安全由存储桶不解析执行保障）
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.txt", "任意文本内容".getBytes())));
        assertDoesNotThrow(() -> RpmOssUploadGuards.assertUploadAllowed(
            file("a.md", "# markdown".getBytes())));
    }

    @Test
    void shouldKeepExistingGuards() {
        assertThrows(ServiceException.class,
            () -> RpmOssUploadGuards.assertUploadAllowed(file("a.html", "<html/>".getBytes())));
        assertThrows(ServiceException.class,
            () -> RpmOssUploadGuards.assertUploadAllowed(file("a.pdf", new byte[0])));
        assertThrows(ServiceException.class,
            () -> RpmOssUploadGuards.assertUploadAllowed(file("a.pdf", null)));
    }
}
