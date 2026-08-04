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

    private RpmOssUploadGuards() {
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
