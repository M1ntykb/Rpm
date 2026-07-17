package org.dromara.rpm.service.support.invoice;

/**
 * 外部电子发票解析客户端（税中网等商业 API 预留）。
 */
public interface InvoiceExternalParseClient {

    boolean isEnabled();

    /**
     * 尝试解析；不可用或失败返回 null。
     */
    InvoiceParseResult parse(byte[] fileBytes, String fileName);
}
