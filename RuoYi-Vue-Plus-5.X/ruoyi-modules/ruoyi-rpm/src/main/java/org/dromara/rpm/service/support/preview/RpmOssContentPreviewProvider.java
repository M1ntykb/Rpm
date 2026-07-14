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
 * Office HTML：{@link #tryFillOfficeHtmlPreview} 在 kkFileView 不可用或失败时由
 * {@link org.dromara.system.service.impl.SysOssServiceImpl} 调用，返回 {@code content-html}。
 * 产品默认仍优先 kkFileView 保留原版式。
 */
@Slf4j
@Service
public class RpmOssContentPreviewProvider implements ISysOssContentPreviewProvider {

    private static final Set<String> TEXT_SUFFIXES = Set.of("txt", "csv", "md", "xml", "json", "log");

    /** 支持 POI 渲染为 HTML 的 Office 后缀（不含 ppt，版式复杂且 kkFileView 更合适） */
    private static final Set<String> OFFICE_HTML_SUFFIXES = Set.of("doc", "docx", "xls", "xlsx");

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
     * kkFileView 不可用/失败时的 Office→HTML 回退。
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
            String html;
            if ("docx".equals(suffix)) {
                html = OssDocumentPreviewHtmlRenderer.docxToHtml(bytes);
            } else if ("doc".equals(suffix)) {
                html = OssDocumentPreviewHtmlRenderer.docToHtml(bytes);
            } else {
                html = OssDocumentPreviewHtmlRenderer.excelToHtml(bytes, suffix);
            }
            if (StringUtils.isBlank(html)) {
                return false;
            }
            target.setPreviewMode("content-html");
            target.setContentHtml(html);
            target.setOcrUsed(false);
            target.setPreviewHint("当前为文档识别预览（kkFileView 不可用时的回退），版式可能与原件不同");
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
        // GBK 回退：GBK 解码仍可能产生 U+FFFD（既非 UTF-8 也非 GBK 的字节序列），记录但不抛异常，
        // 保持「尽力解码、前端兜底」语义，避免文本预览因编码识别失败而整体不可用。
        String gbk = new String(bytes, Charset.forName("GBK"));
        if (gbk.contains("\uFFFD")) {
            log.warn("oss content preview decode fallback still has U+FFFD, bytes={} gbkLen={}", bytes.length, gbk.length());
        }
        return gbk;
    }

}
