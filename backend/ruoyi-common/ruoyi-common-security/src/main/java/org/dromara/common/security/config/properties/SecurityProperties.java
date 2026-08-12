package org.dromara.common.security.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Security 配置属性
 *
 * @author Lion Li
 */
@Data
@ConfigurationProperties(prefix = "security")
public class SecurityProperties {

    /**
     * 排除路径
     */
    private String[] excludes;

    /**
     * Cookie 会话允许的额外可信来源，仅接受完整 Origin（协议、主机、可选端口），禁止通配符。
     */
    private String[] trustedOrigins;

}
