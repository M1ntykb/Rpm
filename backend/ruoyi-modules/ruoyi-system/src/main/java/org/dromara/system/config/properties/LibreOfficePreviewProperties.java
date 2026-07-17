package org.dromara.system.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LibreOffice 本机转 PDF 预览（试验开关，默认关闭）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "oss.libreoffice")
public class LibreOfficePreviewProperties {

    /**
     * 是否启用：启用后 doc/docx 预览优先转 PDF，走浏览器原生查看。
     */
    private boolean enabled = false;

    /**
     * soffice 可执行文件路径。
     */
    private String executable = "C:\\Program Files\\LibreOffice\\program\\soffice.exe";

    /**
     * 单次转换超时（秒）。
     */
    private long timeoutSeconds = 120;

}
