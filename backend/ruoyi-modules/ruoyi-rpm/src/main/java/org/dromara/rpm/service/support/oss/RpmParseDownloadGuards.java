package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.system.domain.vo.SysOssVo;

import java.io.ByteArrayOutputStream;

/**
 * 解析类下载限流：发票/合同/OFD 解析前的文件字节上限，防超大文件解析 DoS。
 *
 * <p>{@code sys_oss} 不存文件大小，元数据不可用作前置拦截，故在下载流上直接限流。</p>
 */
public final class RpmParseDownloadGuards {

    /** 解析文件大小上限：50MB（与上传白名单 {@link RpmOssUploadGuards#MAX_FILE_SIZE_BYTES} 一致） */
    public static final long PARSE_MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    private RpmParseDownloadGuards() {
    }

    /**
     * 下载 OSS 对象全部字节，超过 {@link #PARSE_MAX_FILE_SIZE_BYTES} 立即中止并抛业务异常。
     */
    public static byte[] downloadLimited(SysOssVo oss) {
        OssClient storage = OssFactory.instance(oss.getService());
        BoundedByteArrayOutputStream out = new BoundedByteArrayOutputStream();
        try {
            storage.download(oss.getFileName(), out, null);
        } catch (SizeExceededException e) {
            throw new ServiceException("文件超过 50MB，无法在线解析，请拆分或压缩后上传");
        }
        return out.toByteArray();
    }

    private static final class SizeExceededException extends RuntimeException {
    }

    /**
     * 写入字节数超上限即抛 {@link SizeExceededException} 的 ByteArrayOutputStream。
     */
    private static final class BoundedByteArrayOutputStream extends ByteArrayOutputStream {

        private void checkLimit(int len) {
            if ((long) count + len > PARSE_MAX_FILE_SIZE_BYTES) {
                throw new SizeExceededException();
            }
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) {
            checkLimit(len);
            super.write(b, off, len);
        }

        @Override
        public synchronized void write(int b) {
            checkLimit(1);
            super.write(b);
        }
    }
}
