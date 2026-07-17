package org.dromara.rpm.service.support.invoice;

import org.dromara.rpm.config.RpmInvoiceProperties;
import org.springframework.stereotype.Component;

/**
 * 默认空实现：税中网等站点无公开免登录 API，需密钥后再接入。
 */
@Component
public class NoopInvoiceExternalParseClient implements InvoiceExternalParseClient {

    private final RpmInvoiceProperties properties;

    public NoopInvoiceExternalParseClient(RpmInvoiceProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isEnabled() {
        RpmInvoiceProperties.External ext = properties.getExternal();
        return ext != null && ext.isEnabled()
            && ext.getBaseUrl() != null && !ext.getBaseUrl().isBlank()
            && ext.getParsePath() != null && !ext.getParsePath().isBlank();
    }

    @Override
    public InvoiceParseResult parse(byte[] fileBytes, String fileName) {
        // 预留：拿到 AppKey 后在此实现 HTTP 调用
        return null;
    }
}
