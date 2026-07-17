package org.dromara.demo.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.encrypt.annotation.EncryptField;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字段加密演示实体。密钥与算法统一由 {@code mybatis-encryptor} 配置，禁止在源码中硬编码公私钥或口令。
 * 需要演示 RSA/SM2/SM4 时，在运行配置中设置 algorithm、password、publicKey、privateKey 后再调整注解的 algorithm。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("test_demo")
public class TestDemoEncrypt extends TestDemo {

    /**
     * key 键
     */
    @EncryptField
    private String testKey;

    /**
     * 值
     */
    @EncryptField
    private String value;

}
