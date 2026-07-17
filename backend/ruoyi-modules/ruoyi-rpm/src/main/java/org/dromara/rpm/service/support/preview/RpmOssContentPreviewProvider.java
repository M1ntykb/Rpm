package org.dromara.rpm.service.support.preview;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssContentPreviewProvider;
import org.springframework.stereotype.Service;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * OSS 内容识别预览。
 * <p>
 * 默认：txt/csv/md/xml/json/log → {@code content-text}。<br>
 * Office HTML：仅旧版 {@code .doc} → {@code content-html}；docx 由前端 docx-preview 处理。
 */
@Slf4j
@Service
public class RpmOssContentPreviewProvider implements ISysOssContentPreviewProvider {

    private static final Set<String> TEXT_SUFFIXES = Set.of("txt", "csv", "md", "xml", "json", "log");

    /** 支持 POI 渲染为 HTML 的 Office 后缀（仅旧版 .doc） */
    private static final Set<String> OFFICE_HTML_SUFFIXES = Set.of("doc");

    @Override
    public boolean tryFillPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target) {
        if (StringUtils.isBlank(suffix) || bytes == null || bytes.length == 0) {
            return false;
        }
        if (!TEXT_SUFFIXES.contains(suffix)) {
            return false;
        }
        try {
            target.setPreviewMode("content-text");
            target.setContentText(decodeText(bytes));
            target.setOcrUsed(false);
            return true;
        } catch (Exception ex) {
            log.warn("oss content preview failed ossId={} suffix={} msg={}", oss.getOssId(), suffix, ex.getMessage());
        }
        return false;
    }

    /**
     * 旧版 .doc → HTML。
     *
     * @return true 表示已填充 {@code content-html}
     */
    public boolean tryFillOfficeHtmlPreview(SysOssVo oss, String suffix, byte[] bytes, SysOssPreviewVo target) {
        if (StringUtils.isBlank(suffix) || bytes == null || bytes.length == 0) {
            return false;
        }
        if (!OFFICE_HTML_SUFFIXES.contains(suffix)) {
            return false;
        }
        try {
            String html = OssDocumentPreviewHtmlRenderer.docToHtml(bytes);
            if (StringUtils.isBlank(html)) {
                return false;
            }
            target.setPreviewMode("content-html");
            target.setContentHtml(html);
            target.setOcrUsed(false);
            target.setPreviewHint("当前为文档识别预览，版式可能与原件不同");
            return true;
        } catch (Exception ex) {
            log.warn("oss office html preview failed ossId={} suffix={} msg={}",
                oss != null ? oss.getOssId() : null, suffix, ex.getMessage());
            return false;
        }
    }

    public static boolean supportsOfficeHtml(String suffix) {
        return StringUtils.isNotBlank(suffix) && OFFICE_HTML_SUFFIXES.contains(suffix);
    }

    private static String decodeText(byte[] bytes) {
        String utf8 = new String(bytes, StandardCharsets.UTF_8);
        if (!utf8.contains("\uFFFD")) {
            return utf8;
        }
        String gbk = new String(bytes, Charset.forName("GBK"));
        if (gbk.contains("\uFFFD")) {
            log.warn("oss content preview decode fallback still has U+FFFD, bytes={} gbkLen={}", bytes.length, gbk.length());
        }
        return gbk;
    }

}
