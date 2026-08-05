package org.dromara.system.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class SecureUploadServiceTest {

    private SecureUploadService service;

    @BeforeEach
    void setUp() {
        service = new SecureUploadService();
        ReflectionTestUtils.setField(service, "maxFileSize", 50L * 1024 * 1024);
    }

    @Test
    void validate_rejectsForgedPng() {
        MockMultipartFile file = new MockMultipartFile(
            "file", "fake.png", "image/png", "not-a-png".getBytes(StandardCharsets.UTF_8));

        assertThrows(ServiceException.class, () -> service.validate(file));
    }

    @Test
    void validate_scansActiveTextBeyondInitialBytes() {
        String content = "a".repeat(1024) + "<script>alert(1)</script>";
        MockMultipartFile file = new MockMultipartFile(
            "file", "notes.txt", "text/plain", content.getBytes(StandardCharsets.UTF_8));

        assertThrows(ServiceException.class, () -> service.validate(file));
    }

    @Test
    void validate_rejectsZipMasqueradingAsDocx() throws Exception {
        byte[] zip = zipOf(new Entry("random.txt", "not an office document"));
        MockMultipartFile file = new MockMultipartFile(
            "file", "fake.docx", "application/zip", zip);

        assertThrows(ServiceException.class, () -> service.validate(file));
    }

    @Test
    void validate_acceptsMinimalSafeDocxPackage() throws Exception {
        String contentTypes = "<?xml version='1.0' encoding='UTF-8'?>"
            + "<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'>"
            + "<Override PartName='/word/document.xml' "
            + "ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'/>"
            + "</Types>";
        byte[] zip = zipOf(
            new Entry("[Content_Types].xml", contentTypes),
            new Entry("word/document.xml", "<document/>")
        );
        MockMultipartFile file = new MockMultipartFile(
            "file", "safe.docx", "application/octet-stream", zip);

        SecureUploadService.ValidatedUpload validated = service.validate(file);

        assertEquals(".docx", validated.suffix());
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", validated.contentType());
    }

    @Test
    void validate_rejectsSvgAndHtmlExtensions() {
        MockMultipartFile svg = new MockMultipartFile(
            "file", "image.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile html = new MockMultipartFile(
            "file", "page.html", "text/html", "<html/>".getBytes(StandardCharsets.UTF_8));

        assertThrows(ServiceException.class, () -> service.validate(svg));
        assertThrows(ServiceException.class, () -> service.validate(html));
    }

    @Test
    void sanitizeAvatar_reencodesValidPng() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFF336699);
        ByteArrayOutputStream source = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, "png", source));
        MockMultipartFile file = new MockMultipartFile(
            "avatarfile", "profile.png", "image/png", source.toByteArray());

        MultipartFile sanitized = service.sanitizeAvatar(file);

        assertEquals("avatarfile", sanitized.getName());
        assertEquals("avatar.png", sanitized.getOriginalFilename());
        assertEquals("image/png", sanitized.getContentType());
        assertTrue(sanitized.getSize() > 0);
        assertArrayEquals(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47},
            java.util.Arrays.copyOf(sanitized.getBytes(), 4));
    }

    private static byte[] zipOf(Entry... entries) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            for (Entry entry : entries) {
                zip.putNextEntry(new ZipEntry(entry.name()));
                zip.write(entry.content().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }

    private record Entry(String name, String content) {
    }
}
