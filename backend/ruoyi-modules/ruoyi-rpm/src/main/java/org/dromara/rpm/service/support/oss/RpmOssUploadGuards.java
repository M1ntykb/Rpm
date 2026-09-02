package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * RPM 上传安全校验：扩展名/大小白名单 + contentType 按后缀服务端映射。
 *
 * <p>前端 FileUpload 的校验可被绕过，服务端必须独立校验；客户端声明的 contentType 不可信
 * （可伪造 {@code text/html} 造成存储型 XSS），一律按扩展名在服务端重新映射。
 * 白名单不含 html/svg/js 等可在浏览器直接执行的内容类型。</p>
 */
public final class RpmOssUploadGuards {

    /** 单文件大小上限：50MB（与申报表解析上限 PARSE_MAX_FILE_SIZE_BYTES 对齐） */
    public static final long MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    private static final Map<String, String> SUFFIX_CONTENT_TYPES = buildSuffixContentTypes();

    /** 各后缀对应的文件头签名候选（无可靠签名的文本类后缀不在此表，跳过探测） */
    private static final Map<String, byte[][]> SUFFIX_MAGIC = buildSuffixMagic();

    private RpmOssUploadGuards() {
    }

    private static Map<String, byte[][]> buildSuffixMagic() {
        Map<String, byte[][]> m = new HashMap<>();
        m.put("pdf", new byte[][]{{0x25, 0x50, 0x44, 0x46, 0x2D}}); // %PDF-
        m.put("png", new byte[][]{{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}});
        m.put("jpg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}});
        m.put("jpeg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}});
        m.put("gif", new byte[][]{{0x47, 0x49, 0x46, 0x38}}); // GIF8
        m.put("bmp", new byte[][]{{0x42, 0x4D}}); // BM
        // OLE2 复合文档（doc/xls/ppt）
        byte[] ole2 = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1};
        m.put("doc", new byte[][]{ole2});
        m.put("xls", new byte[][]{ole2});
        m.put("ppt", new byte[][]{ole2});
        // ZIP 容器（zip 及 docx/xlsx/pptx/ofd 等 OOXML/OFD 包）：PK\x03\x04 / 空包 PK\x05\x06 / 跨卷 PK\x07\x08
        byte[][] zipSigs = {{0x50, 0x4B, 0x03, 0x04}, {0x50, 0x4B, 0x05, 0x06}, {0x50, 0x4B, 0x07, 0x08}};
        m.put("zip", zipSigs);
        m.put("docx", zipSigs);
        m.put("xlsx", zipSigs);
        m.put("pptx", zipSigs);
        m.put("ofd", zipSigs);
        m.put("rar", new byte[][]{{0x52, 0x61, 0x72, 0x21, 0x1A, 0x07}}); // Rar!
        m.put("7z", new byte[][]{{0x37, 0x7A, (byte) 0xBC, (byte) 0xAF, 0x27, 0x1C}}); // 7z
        return Collections.unmodifiableMap(m);
    }

    private static Map<String, String> buildSuffixContentTypes() {
        Map<String, String> m = new HashMap<>();
        m.put("pdf", "application/pdf");
        m.put("doc", "application/msword");
        m.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        m.put("xls", "application/vnd.ms-excel");
        m.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        m.put("ppt", "application/vnd.ms-powerpoint");
        m.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        m.put("txt", "text/plain");
        m.put("csv", "text/csv");
        m.put("md", "text/markdown");
        m.put("png", "image/png");
        m.put("jpg", "image/jpeg");
        m.put("jpeg", "image/jpeg");
        m.put("gif", "image/gif");
        m.put("bmp", "image/bmp");
        m.put("webp", "image/webp");
        m.put("ofd", "application/ofd");
        m.put("xml", "application/xml");
        m.put("zip", "application/zip");
        m.put("rar", "application/vnd.rar");
        m.put("7z", "application/x-7z-compressed");
        return Collections.unmodifiableMap(m);
    }

    /**
     * 校验文件非空、大小与扩展名白名单，不通过直接抛业务异常。
     */
    public static void assertUploadAllowed(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw RpmOssUploadErrorMessages.fileRequired();
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw RpmOssUploadErrorMessages.fileSizeExceeded();
        }
        String suffix = suffixOf(file.getOriginalFilename());
        if (suffix == null || !SUFFIX_CONTENT_TYPES.containsKey(suffix)) {
            throw RpmOssUploadErrorMessages.fileTypeNotAllowed();
        }
        assertMagicBytes(file, suffix);
    }

    /**
     * 文件头（magic bytes）探测：有可靠签名的二进制类型必须匹配，防恶意内容伪装合法后缀。
     * 文本类（txt/csv/md）无固定签名，跳过；xml 校验声明/根元素起始符（允许 UTF-8 BOM）。
     */
    private static void assertMagicBytes(MultipartFile file, String suffix) {
        if ("xml".equals(suffix)) {
            assertXmlLike(file);
            return;
        }
        if ("webp".equals(suffix)) {
            // RIFF 容器 + WEBP 四字节标记
            byte[] head = readHead(file);
            if (head.length >= 12
                && head[0] == 0x52 && head[1] == 0x49 && head[2] == 0x46 && head[3] == 0x46
                && head[8] == 0x57 && head[9] == 0x45 && head[10] == 0x42 && head[11] == 0x50) {
                return;
            }
            throw RpmOssUploadErrorMessages.fileContentMismatch();
        }
        byte[][] signatures = SUFFIX_MAGIC.get(suffix);
        if (signatures == null) {
            return;
        }
        byte[] head = readHead(file);
        for (byte[] signature : signatures) {
            if (head.length >= signature.length && startsWith(head, signature)) {
                return;
            }
        }
        throw RpmOssUploadErrorMessages.fileContentMismatch();
    }

    private static void assertXmlLike(MultipartFile file) {
        byte[] head = readHead(file);
        int offset = 0;
        // 跳过 UTF-8 BOM
        if (head.length >= 3
            && (head[0] & 0xFF) == 0xEF && (head[1] & 0xFF) == 0xBB && (head[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        // 跳过空白后以 '<' 起始（<?xml 声明或根元素均可）
        while (offset < head.length && Character.isWhitespace(head[offset])) {
            offset++;
        }
        if (offset < head.length && head[offset] == 0x3C) {
            return;
        }
        throw RpmOssUploadErrorMessages.fileContentMismatch();
    }

    private static byte[] readHead(MultipartFile file) {
        byte[] head = new byte[12];
        int n;
        try (InputStream in = file.getInputStream()) {
            n = in.read(head);
        } catch (IOException ex) {
            throw RpmOssUploadErrorMessages.fileContentMismatch();
        }
        if (n <= 0) {
            throw RpmOssUploadErrorMessages.fileContentMismatch();
        }
        if (n < head.length) {
            byte[] trimmed = new byte[n];
            System.arraycopy(head, 0, trimmed, 0, n);
            return trimmed;
        }
        return head;
    }

    private static boolean startsWith(byte[] head, byte[] signature) {
        for (int i = 0; i < signature.length; i++) {
            if (head[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * 按文件名后缀返回服务端认定的 contentType；未知后缀回退 octet-stream（下载而非渲染）。
     */
    public static String resolveContentType(String fileName) {
        String suffix = suffixOf(fileName);
        if (suffix == null) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        return SUFFIX_CONTENT_TYPES.getOrDefault(suffix, MediaType.APPLICATION_OCTET_STREAM_VALUE);
    }

    /**
     * 包装原始文件，使下游（SysOssServiceImpl -&gt; MinIO）使用服务端映射的 contentType。
     */
    public static MultipartFile withServerContentType(MultipartFile file) {
        return new ContentTypeOverridingMultipartFile(file, resolveContentType(file.getOriginalFilename()));
    }

    private static String suffixOf(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            return null;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot >= fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dot + 1).trim().toLowerCase();
    }

    private record ContentTypeOverridingMultipartFile(MultipartFile delegate, String contentTypeOverride) implements MultipartFile {

        @Override
        public String getName() {
            return delegate.getName();
        }

        @Override
        public String getOriginalFilename() {
            return delegate.getOriginalFilename();
        }

        @Override
        public String getContentType() {
            return contentTypeOverride;
        }

        @Override
        public boolean isEmpty() {
            return delegate.isEmpty();
        }

        @Override
        public long getSize() {
            return delegate.getSize();
        }

        @Override
        public byte[] getBytes() throws IOException {
            return delegate.getBytes();
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return delegate.getInputStream();
        }

        @Override
        public void transferTo(File dest) throws IOException, IllegalStateException {
            delegate.transferTo(dest);
        }
    }
}
