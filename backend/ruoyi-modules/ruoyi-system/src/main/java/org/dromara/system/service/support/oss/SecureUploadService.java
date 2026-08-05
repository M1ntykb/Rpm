package org.dromara.system.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** 文件上传内容校验与头像安全重编码。 */
@Service
public class SecureUploadService {
    private static final long AVATAR_MAX_BYTES = 5L * 1024 * 1024;
    private static final int AVATAR_MAX_EDGE = 4096;
    private static final long AVATAR_MAX_PIXELS = 16_000_000L;
    private static final int SIGNATURE_BYTES = 512;
    private static final int TEXT_SCAN_BUFFER_BYTES = 8192;
    private static final int TEXT_SCAN_OVERLAP_CHARS = 256;
    private static final int OPEN_XML_MAX_ENTRIES = 10_000;
    private static final int OPEN_XML_CONTENT_TYPES_MAX_BYTES = 128 * 1024;
    private static final Set<String> TEXT_EXTENSIONS = Set.of("txt", "csv", "md");
    private static final Pattern ACTIVE_TEXT_CONTENT = Pattern.compile(
        "(?is)<\\s*(?:!doctype\\s+html|\\?xml|html\\b|script\\b|svg\\b|iframe\\b|object\\b|embed\\b|link\\b|meta\\b|style\\b|form\\b|base\\b)"
            + "|\\bon[a-z]{3,}\\s*=|javascript\\s*:|data\\s*:\\s*text/html");
    private static final Map<String, String> MIME_TYPES = Map.ofEntries(
        Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"), Map.entry("png", "image/png"),
        Map.entry("gif", "image/gif"), Map.entry("pdf", "application/pdf"), Map.entry("zip", "application/zip"),
        Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        Map.entry("doc", "application/msword"), Map.entry("xls", "application/vnd.ms-excel"),
        Map.entry("ppt", "application/vnd.ms-powerpoint"), Map.entry("txt", "text/plain"),
        Map.entry("csv", "text/csv"), Map.entry("md", "text/markdown"));

    @Value("${security.upload.max-file-size-bytes:52428800}")
    private long maxFileSize;

    public ValidatedUpload validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        if (file.getSize() > maxFileSize) {
            throw new ServiceException("上传文件超过允许的大小");
        }
        String filename = StringUtils.blankToDefault(file.getOriginalFilename(), "");
        int dot = filename.lastIndexOf('.');
        String extension = dot >= 0 ? filename.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String mimeType = MIME_TYPES.get(extension);
        if (mimeType == null) {
            throw new ServiceException("不允许上传该文件类型");
        }
        try {
            if (TEXT_EXTENSIONS.contains(extension)) {
                try (InputStream input = file.getInputStream()) {
                    if (containsActiveTextContent(input)) {
                        throw new ServiceException("文本文件包含不安全的主动内容");
                    }
                }
            } else {
                try (InputStream input = file.getInputStream()) {
                    if (!matchesSignature(extension, input.readNBytes(SIGNATURE_BYTES))) {
                        throw new ServiceException("文件内容与扩展名不匹配");
                    }
                }
                if (StringUtils.equalsAny(extension, "docx", "xlsx", "pptx")
                    && !matchesOpenXmlPackage(file, extension)) {
                    throw new ServiceException("Office 文件结构与扩展名不匹配或包含主动内容");
                }
            }
        } catch (IOException e) {
            throw new ServiceException("读取上传文件失败");
        }
        return new ValidatedUpload('.' + extension, mimeType);
    }

    public MultipartFile sanitizeAvatar(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > AVATAR_MAX_BYTES) {
            throw new ServiceException("头像不能为空且不得超过 5MB");
        }
        try (ImageInputStream imageInput = ImageIO.createImageInputStream(file.getInputStream())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw new ServiceException("头像内容不是有效图片");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!StringUtils.equalsAnyIgnoreCase(format, "jpeg", "jpg", "png")) {
                    throw new ServiceException("头像仅支持 JPEG 或 PNG");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > AVATAR_MAX_EDGE || height > AVATAR_MAX_EDGE
                    || (long) width * height > AVATAR_MAX_PIXELS) {
                    throw new ServiceException("头像分辨率过大");
                }
                BufferedImage image = reader.read(0);
                String outputFormat = format.startsWith("jp") ? "jpg" : "png";
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                if (!ImageIO.write(image, outputFormat, output)) {
                    throw new ServiceException("头像重编码失败");
                }
                String contentType = "jpg".equals(outputFormat) ? "image/jpeg" : "image/png";
                return new MemoryMultipartFile("avatarfile", "avatar." + outputFormat, contentType, output.toByteArray());
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new ServiceException("头像解析失败");
        }
    }

    private boolean containsActiveTextContent(InputStream input) throws IOException {
        byte[] buffer = new byte[TEXT_SCAN_BUFFER_BYTES];
        String carry = "";
        int read;
        while ((read = input.read(buffer)) != -1) {
            String window = carry + new String(buffer, 0, read, StandardCharsets.ISO_8859_1).replace("\0", "");
            if (ACTIVE_TEXT_CONTENT.matcher(window).find()) {
                return true;
            }
            carry = window.substring(Math.max(0, window.length() - TEXT_SCAN_OVERLAP_CHARS));
        }
        return false;
    }

    private boolean matchesOpenXmlPackage(MultipartFile file, String extension) throws IOException {
        Path tempFile = Files.createTempFile("secure-upload-", ".zip");
        try {
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            try (ZipFile zip = new ZipFile(tempFile.toFile())) {
                boolean expectedMainPart = false;
                ZipEntry contentTypesEntry = null;
                int entryCount = 0;
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (++entryCount > OPEN_XML_MAX_ENTRIES) {
                        return false;
                    }
                    String name = entry.getName().replace('\\', '/');
                    String lowerName = name.toLowerCase(Locale.ROOT);
                    if ("[content_types].xml".equals(lowerName)) {
                        contentTypesEntry = entry;
                    }
                    expectedMainPart |= switch (extension) {
                        case "docx" -> "word/document.xml".equals(lowerName);
                        case "xlsx" -> "xl/workbook.xml".equals(lowerName);
                        case "pptx" -> "ppt/presentation.xml".equals(lowerName);
                        default -> false;
                    };
                    if (lowerName.endsWith("vbaproject.bin") || lowerName.contains("/activex/")
                        || lowerName.contains("/embeddings/")) {
                        return false;
                    }
                }
                return expectedMainPart && matchesOpenXmlContentType(zip, contentTypesEntry, extension);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private boolean matchesOpenXmlContentType(ZipFile zip, ZipEntry entry, String extension) throws IOException {
        if (entry == null || entry.getSize() < 0 || entry.getSize() > OPEN_XML_CONTENT_TYPES_MAX_BYTES) {
            return false;
        }
        String contentTypes;
        try (InputStream input = zip.getInputStream(entry)) {
            byte[] bytes = input.readNBytes(OPEN_XML_CONTENT_TYPES_MAX_BYTES + 1);
            if (bytes.length > OPEN_XML_CONTENT_TYPES_MAX_BYTES) {
                return false;
            }
            contentTypes = new String(bytes, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        }
        if (contentTypes.contains("macroenabled") || contentTypes.contains("vba")) {
            return false;
        }
        String expected = switch (extension) {
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml";
            default -> "";
        };
        return contentTypes.contains(expected);
    }

    private boolean matchesSignature(String extension, byte[] bytes) {
        return switch (extension) {
            case "jpg", "jpeg" -> starts(bytes, 0xFF, 0xD8, 0xFF);
            case "png" -> starts(bytes, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "gif" -> startsAscii(bytes, "GIF87a") || startsAscii(bytes, "GIF89a");
            case "pdf" -> startsAscii(bytes, "%PDF-");
            case "zip", "docx", "xlsx", "pptx" -> starts(bytes, 0x50, 0x4B, 0x03, 0x04)
                || starts(bytes, 0x50, 0x4B, 0x05, 0x06) || starts(bytes, 0x50, 0x4B, 0x07, 0x08);
            case "doc", "xls", "ppt" -> starts(bytes, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
            default -> false;
        };
    }

    private boolean starts(byte[] bytes, int... expected) {
        if (bytes.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((bytes[i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean startsAscii(byte[] bytes, String expected) {
        return starts(bytes, expected.chars().toArray());
    }

    public record ValidatedUpload(String suffix, String contentType) {
    }

    private record MemoryMultipartFile(String name, String originalFilename, String contentType, byte[] bytes)
        implements MultipartFile {
        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return bytes.length == 0;
        }

        @Override
        public long getSize() {
            return bytes.length;
        }

        @Override
        public byte[] getBytes() {
            return bytes.clone();
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void transferTo(File dest) throws IOException {
            Files.write(dest.toPath(), bytes);
        }
    }
}
