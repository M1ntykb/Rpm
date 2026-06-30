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
 * OSS 内容识别预览（纯文本类）。
 * <p>
 * 仅处理 txt/csv/md/xml/json/log 等纯文本格式，直接解码为文本在页面内预览。
 * Office（doc/docx/xls/xlsx/ppt）与 PDF 交由 kkFileView 预览，以保留原版式。
 */
@Slf4j
@Service
public class RpmOssContentPreviewProvider implements ISysOssContentPreviewProvider {

    private static final Set<String> TEXT_SUFFIXES = Set.of("txt", "csv", "md", "xml", "json", "log");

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
