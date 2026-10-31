package org.dromara.common.oss.core;

import com.sun.net.httpserver.HttpServer;
import org.dromara.common.oss.entity.UploadResult;
import org.dromara.common.oss.properties.OssProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.io.ByteArrayInputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OssClientHttpTest {

    @Test
    @Timeout(15)
    void bufferedUploadSendsOriginalBytesWithoutBlockingSubscription() throws Exception {
        byte[] bytes = "科研项目验收附件".getBytes(StandardCharsets.UTF_8);
        String eTag = HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(bytes));
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<byte[]> received = new AtomicReference<>();
        server.createContext("/", exchange -> {
            received.set(exchange.getRequestBody().readAllBytes());
            exchange.getResponseHeaders().set("ETag", "\"" + eTag + "\"");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        OssClient storage = new OssClient("local-http-test", properties(server));
        try {
            UploadResult result = storage.upload(new ByteArrayInputStream(bytes), "test.txt", (long) bytes.length, "text/plain");
            assertEquals("test.txt", result.getFilename());
            assertArrayEquals(bytes, received.get(), "S3 兼容端应收到原始文件内容，不包含 aws-chunked 编码数据");
        } finally {
            close(storage);
            server.stop(0);
        }
    }

    @Test
    @Timeout(15)
    void missingObjectAndUnresponsiveFallbackFinishWithinProbeDeadline() throws Exception {
        HttpServer primary = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        HttpServer fallback = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ExecutorService delayedResponses = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "oss-test-slow-response");
            thread.setDaemon(true);
            return thread;
        });
        primary.createContext("/", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        fallback.setExecutor(delayedResponses);
        fallback.createContext("/", exchange -> {
            try {
                Thread.sleep(30_000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        primary.start();
        fallback.start();
        OssProperties properties = properties(primary);
        properties.setExt1("{\"failover\":{\"endpoint\":\"127.0.0.1:" + fallback.getAddress().getPort()
            + "\",\"accessKey\":\"test-access\",\"secretKey\":\"test-secret\",\"bucketName\":\"rpm\",\"isHttps\":\"N\"}}");
        OssClient storage = new OssClient("local-http-test", properties);
        try {
            long started = System.nanoTime();
            assertFalse(storage.exists("missing.txt"));
            assertTrue(Duration.ofNanos(System.nanoTime() - started).toSeconds() < 9,
                "只读重名探测应受到明确超时限制，不能阻塞整个上传等待离线备端");
        } finally {
            close(storage);
            primary.stop(0);
            fallback.stop(0);
            delayedResponses.shutdownNow();
        }
    }

    private static OssProperties properties(HttpServer server) {
        OssProperties properties = new OssProperties();
        properties.setEndpoint("127.0.0.1:" + server.getAddress().getPort());
        properties.setIsHttps("N");
        properties.setAccessKey("test-access");
        properties.setSecretKey("test-secret");
        properties.setBucketName("rpm");
        properties.setRegion("us-east-1");
        return properties;
    }

    private static void close(OssClient storage) {
        Object fallback = ReflectionTestUtils.getField(storage, "fallbackTarget");
        if (fallback != null) {
            ((S3TransferManager) ReflectionTestUtils.invokeMethod(fallback, "transferManager")).close();
            ((S3AsyncClient) ReflectionTestUtils.invokeMethod(fallback, "client")).close();
        }
        ((S3TransferManager) ReflectionTestUtils.getField(storage, "transferManager")).close();
        ((S3AsyncClient) ReflectionTestUtils.getField(storage, "client")).close();
    }
}
