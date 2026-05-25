package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * 申报表解析器公共工具（后缀判断、流读取、魔数探测）。
 */
final class RpmApplyFormParserSupport {

    private RpmApplyFormParserSupport() {
    }

    static boolean hasSuffix(String filename, String suffix) {
        if (StringUtils.isBlank(filename) || StringUtils.isBlank(suffix)) {
            return false;
        }
        String normalized = suffix.startsWith(".") ? suffix : "." + suffix;
        return filename.toLowerCase(Locale.ROOT).endsWith(normalized.toLowerCase(Locale.ROOT));
    }

    static boolean startsWithMagic(InputStream peek, byte[] magic) throws IOException {
        if (peek == null || magic == null || magic.length == 0) {
            return false;
        }
        if (!peek.markSupported()) {
            return false;
        }
        peek.mark(magic.length + 1);
        byte[] head = peek.readNBytes(magic.length);
        peek.reset();
        if (head.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (head[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }

    static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toByteArray();
    }
}
