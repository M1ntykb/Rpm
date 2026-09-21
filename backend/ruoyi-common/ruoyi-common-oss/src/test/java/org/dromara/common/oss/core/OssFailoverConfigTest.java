package org.dromara.common.oss.core;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.net.ConnectException;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 故障转移：ext1 解析与错误分类。
 */
class OssFailoverConfigTest {

    @Test
    void parse_blankOrInvalid_returnsNull() {
        assertNull(OssFailoverConfig.parse(null));
        assertNull(OssFailoverConfig.parse(""));
        assertNull(OssFailoverConfig.parse("not-json"));
        assertNull(OssFailoverConfig.parse("{\"other\":{}}"));
        assertNull(OssFailoverConfig.parse("{\"failover\":{\"endpoint\":\"\"}}"));
    }

    @Test
    void parse_valid_returnsConfig() {
        String ext1 = "{\"failover\":{\"endpoint\":\"172.16.17.102:9994\",\"accessKey\":\"minio\",\"secretKey\":\"s3\",\"bucketName\":\"b1\",\"isHttps\":\"N\"}}";
        OssFailoverConfig cfg = OssFailoverConfig.parse(ext1);
        assertNotNull(cfg);
        assertEquals("172.16.17.102:9994", cfg.getEndpoint());
        assertEquals("minio", cfg.getAccessKey());
        assertEquals("s3", cfg.getSecretKey());
        assertEquals("b1", cfg.getBucketName());
        assertEquals("N", cfg.getIsHttps());
    }

    @Test
    void isConnectionError_classifiesConnectAndSdk() {
        assertTrue(OssClient.isConnectionError(new CompletionException(new ConnectException("Connection refused"))));
        assertTrue(OssClient.isConnectionError(new RuntimeException(new java.net.UnknownHostException("minio"))));
        assertFalse(OssClient.isConnectionError(NoSuchKeyException.builder().message("no key").build()));
        assertFalse(OssClient.isConnectionError(S3Exception.builder().statusCode(403).message("forbidden").build()));
    }

    @Test
    void isNotFound_classifies404AndNoSuchKey() {
        assertTrue(OssClient.isNotFound(new CompletionException(NoSuchKeyException.builder().message("no key").build())));
        assertTrue(OssClient.isNotFound(S3Exception.builder().statusCode(404).message("not found").build()));
        assertFalse(OssClient.isNotFound(S3Exception.builder().statusCode(403).message("forbidden").build()));
        assertFalse(OssClient.isNotFound(new ConnectException("refused")));
    }
}
