package org.dromara.common.encrypt.utils;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AES/CBC 协议 v2：Base64(IV||密文)，需与前端 crypto-js CBC/Pkcs7 互认。
 */
@Tag("dev")
@Tag("local")
class EncryptUtilsAesCbcTest {

    @Test
    void javaRoundTrip() {
        String key = "12345678901234567890123456789012";
        String plain = "{\"username\":\"admin\",\"password\":\"x\"}";
        String payload = EncryptUtils.encryptByAesCbc(plain, key);
        assertEquals(plain, EncryptUtils.decryptByAesCbc(payload, key));
    }

    /**
     * crypto-js: IV=UTF8('1234567890123456'), key=32 位数字串，
     * payload = Base64(iv || ciphertext)。
     */
    @Test
    void decryptCryptoJsCbcFixture() {
        String key = "12345678901234567890123456789012";
        String payload = "MTIzNDU2Nzg5MDEyMzQ1NpA5KXQKU4hY1TuCPVHQTOuOvntARhRleiSBZyMaMsDXxqnQybk8QZ7buoZ1r3gu4w==";
        String expected = "{\"username\":\"admin\",\"password\":\"x\"}";
        assertEquals(expected, EncryptUtils.decryptByAesCbc(payload, key));
    }
}
