package org.dromara.common.oss.core;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.utils.DateUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.common.oss.constant.OssConstant;
import org.dromara.common.oss.entity.UploadResult;
import org.dromara.common.oss.enums.AccessPolicyType;
import org.dromara.common.oss.exception.OssException;
import org.dromara.common.oss.properties.OssProperties;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.async.AsyncResponseTransformer;
import software.amazon.awssdk.core.async.BlockingInputStreamAsyncRequestBody;
import software.amazon.awssdk.core.async.ResponsePublisher;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.*;
import software.amazon.awssdk.transfer.s3.progress.LoggingTransferListener;

import java.io.*;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * S3 存储协议 所有兼容S3协议的云厂商均支持
 * 阿里云 腾讯云 七牛云 minio
 *
 * @author AprilWind
 */
@Slf4j
public class OssClient {
    /**
     * 上传写流等待超时（秒）：
     * 原 120 秒在 OSS 网络异常时会导致业务接口长时间阻塞，这里下调为 20 秒以便快速失败并提示用户重试。
     */
    private static final long DEFAULT_UPLOAD_SUBSCRIBE_TIMEOUT_SECONDS = 20L;
    private static final String GLOBAL_UPLOAD_SUBSCRIBE_TIMEOUT_KEY = "oss.upload-subscribe-timeout-seconds";

    /** 主端连接失败后，多少毫秒内直接走备端（到期后自动回探主端） */
    private static final long PRIMARY_DOWN_TTL_MS = 60_000L;

    /**
     * 服务商
     */
    private final String configKey;

    /**
     * 配置属性
     */
    private final OssProperties properties;

    /**
     * Amazon S3 异步客户端
     */
    private final S3AsyncClient client;

    /**
     * 用于管理 S3 数据传输的高级工具
     */
    private final S3TransferManager transferManager;

    /**
     * AWS S3 预签名 URL 的生成器
     */
    private final S3Presigner presigner;

    /** 故障转移备端配置（来自 ext1 JSON，可为空） */
    private final OssFailoverConfig failoverConfig;

    /** 备端客户端（懒加载） */
    private volatile OssTarget fallbackTarget;

    /** 主端熔断截止时间戳（epoch ms）；0 表示主端健康 */
    private volatile long primaryDownUntilMs = 0L;

    /**
     * 一次调用实际使用的 S3 目标端。
     *
     * @param client          S3 异步客户端
     * @param transferManager 传输管理器
     * @param presigner       预签名器
     * @param baseUrl         该端的对象 URL 前缀（.../bucket）
     * @param fallback        是否为备端
     */
    private record OssTarget(S3AsyncClient client, S3TransferManager transferManager, S3Presigner presigner,
                             String baseUrl, boolean fallback) {
    }

    /** 读操作「主端 404」信号：驱动执行器回源备端 */
    private static final class NotFoundSignal extends RuntimeException {
        private NotFoundSignal(Throwable cause) {
            super(cause);
        }
    }

    /**
     * 构造方法
     *
     * @param configKey     配置键
     * @param ossProperties Oss配置属性
     */
    public OssClient(String configKey, OssProperties ossProperties) {
        this.configKey = configKey;
        this.properties = ossProperties;
        try {
            // 创建 AWS 认证信息
            StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey()));

            // MinIO 使用 HTTPS 限制使用域名访问，站点填域名。需要启用路径样式访问
            boolean isStyle = !StringUtils.containsAny(properties.getEndpoint(), OssConstant.CLOUD_SERVICE);

            // 创建AWS基于 Netty 的 S3 客户端
            this.client = S3AsyncClient.builder()
                .credentialsProvider(credentialsProvider)
                .endpointOverride(URI.create(getEndpoint()))
                .region(of())
                .forcePathStyle(isStyle)
                .httpClient(NettyNioAsyncHttpClient.builder()
                    .connectionTimeout(Duration.ofSeconds(60))
                    .connectionAcquisitionTimeout(Duration.ofSeconds(30))
                    .maxConcurrency(100)
                    .maxPendingConnectionAcquires(1000)
                    .build())
                .build();

            //AWS基于 CRT 的 S3 AsyncClient 实例用作 S3 传输管理器的底层客户端
            this.transferManager = S3TransferManager.builder().s3Client(this.client).build();

            // 创建 S3 配置对象
            S3Configuration config = S3Configuration.builder().chunkedEncodingEnabled(false)
                .pathStyleAccessEnabled(isStyle).build();

            // 云厂商：预签名用 domain；MinIO：若配置了浏览器可达 domain，则预签名用 domain，
            // SDK 上传/下载仍用 endpoint（可内网 127.0.0.1）。勿把 domain 配成带路径前缀的 Nginx 反代。
            URI presignEndpoint = URI.create(
                (isCloudService() || StringUtils.isNotEmpty(properties.getDomain())) ? getDomain() : getEndpoint());

            // 创建 预签名 URL 的生成器 实例，用于生成 S3 预签名 URL
            this.presigner = S3Presigner.builder()
                .region(of())
                .credentialsProvider(credentialsProvider)
                .endpointOverride(presignEndpoint)
                .serviceConfiguration(config)
                .build();

        } catch (Exception e) {
            if (e instanceof OssException) {
                throw e;
            }
            throw new OssException("配置错误! 请检查系统配置:[" + e.getMessage() + "]");
        }
        this.failoverConfig = OssFailoverConfig.parse(ossProperties.getExt1());
        if (this.failoverConfig != null) {
            log.info("[oss-failover] 已启用 key={} 主端={} 备端={}", configKey, properties.getEndpoint(), this.failoverConfig.getEndpoint());
        }
    }

    // ---------- 故障转移基础设施 ----------

    private OssTarget primaryTarget() {
        return new OssTarget(client, transferManager, presigner, getUrl(), false);
    }

    /** 懒加载备端客户端组（双检锁，线程安全） */
    private OssTarget fallbackTarget() {
        OssTarget t = fallbackTarget;
        if (t == null) {
            synchronized (this) {
                t = fallbackTarget;
                if (t == null) {
                    t = buildFallbackTarget();
                    fallbackTarget = t;
                }
            }
        }
        return t;
    }

    private OssTarget buildFallbackTarget() {
        OssFailoverConfig fc = failoverConfig;
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(
            AwsBasicCredentials.create(fc.getAccessKey(), fc.getSecretKey()));
        String header = OssConstant.IS_HTTPS.equals(fc.getIsHttps()) ? Constants.HTTPS : Constants.HTTP;
        String endpoint = header + fc.getEndpoint();
        boolean isStyle = !StringUtils.containsAny(fc.getEndpoint(), OssConstant.CLOUD_SERVICE);
        Region region = StringUtils.isNotEmpty(fc.getRegion()) ? Region.of(fc.getRegion()) : Region.US_EAST_1;
        S3AsyncClient c = S3AsyncClient.builder()
            .credentialsProvider(credentialsProvider)
            .endpointOverride(URI.create(endpoint))
            .region(region)
            .forcePathStyle(isStyle)
            .httpClient(NettyNioAsyncHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(60))
                .connectionAcquisitionTimeout(Duration.ofSeconds(30))
                .maxConcurrency(100)
                .maxPendingConnectionAcquires(1000)
                .build())
            .build();
        S3TransferManager tm = S3TransferManager.builder().s3Client(c).build();
        S3Configuration config = S3Configuration.builder().chunkedEncodingEnabled(false)
            .pathStyleAccessEnabled(isStyle).build();
        String presignEndpoint = StringUtils.isNotEmpty(fc.getDomain())
            ? (fc.getDomain().startsWith(Constants.HTTP) ? fc.getDomain() : header + fc.getDomain())
            : endpoint;
        S3Presigner p = S3Presigner.builder()
            .region(region)
            .credentialsProvider(credentialsProvider)
            .endpointOverride(URI.create(presignEndpoint))
            .serviceConfiguration(config)
            .build();
        return new OssTarget(c, tm, p, buildBaseUrl(header, fc.getEndpoint(), fc.getDomain(), failoverBucket()), true);
    }

    /** 备端桶名：缺省与主端一致 */
    private String failoverBucket() {
        return StringUtils.isNotEmpty(failoverConfig.getBucketName())
            ? failoverConfig.getBucketName() : properties.getBucketName();
    }

    /** 与 {@link #getUrl()} 同规则，从散落字段拼对象 URL 前缀 */
    private static String buildBaseUrl(String header, String endpoint, String domain, String bucket) {
        if (StringUtils.containsAny(endpoint, OssConstant.CLOUD_SERVICE)) {
            return header + (StringUtils.isNotEmpty(domain) ? domain : bucket + "." + endpoint);
        }
        if (StringUtils.isNotEmpty(domain)) {
            return (domain.startsWith(Constants.HTTPS) || domain.startsWith(Constants.HTTP))
                ? domain + StringUtils.SLASH + bucket : header + domain + StringUtils.SLASH + bucket;
        }
        return header + endpoint + StringUtils.SLASH + bucket;
    }

    private boolean preferFallback() {
        return failoverConfig != null && System.currentTimeMillis() < primaryDownUntilMs;
    }

    private void markPrimaryDown() {
        primaryDownUntilMs = System.currentTimeMillis() + PRIMARY_DOWN_TTL_MS;
        log.warn("[oss-failover] 主端连接失败，{}ms 内优先走备端 key={}", PRIMARY_DOWN_TTL_MS, configKey);
    }

    private void markPrimaryUp() {
        primaryDownUntilMs = 0L;
    }

    /** 连接级故障（可触发切换）：连接拒绝/超时/域名解析失败等 */
    static boolean isConnectionError(Throwable e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof ConnectException || cause instanceof SocketTimeoutException
                || cause instanceof UnknownHostException) {
                return true;
            }
            if (cause instanceof software.amazon.awssdk.core.exception.SdkClientException sdk) {
                String msg = String.valueOf(sdk.getMessage());
                if (msg.contains("Unable to execute HTTP request") || msg.contains("Connection")
                    || msg.contains("connect") || msg.contains("timed out")) {
                    return true;
                }
            }
            if (cause instanceof java.io.IOException && !(cause instanceof S3Exception)) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /** 对象不存在（404 / NoSuchKey） */
    static boolean isNotFound(Throwable e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof NoSuchKeyException) {
                return true;
            }
            if (cause instanceof S3Exception s3e && s3e.statusCode() == 404) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /** 解包异步调用外层异常 */
    private static Throwable unwrap(Throwable e) {
        if ((e instanceof CompletionException || e instanceof ExecutionException) && e.getCause() != null) {
            return e.getCause();
        }
        return e;
    }

    private OssException wrapFail(String op, Throwable e) {
        Throwable real = unwrap(e);
        if (real instanceof OssException oe) {
            return oe;
        }
        return new OssException(op + "失败，请检查配置信息:[" + real.getMessage() + "]");
    }

    /**
     * 故障转移执行器。
     *
     * <p>默认先主端：主端连接失败 → 熔断标记并切备端；读操作（retryOnNotFound=true）主端 404 也回源备端。
     * 熔断期内先备端，备端失败再回探主端（成功则解除熔断）。
     *
     * @param op              操作名（用于异常文案）
     * @param retryOnNotFound 主端 404 时是否回源备端
     * @param action          实际 S3 调用
     */
    private <T> T executeWithFailover(String op, boolean retryOnNotFound, Function<OssTarget, T> action) {
        OssTarget primary = primaryTarget();
        OssTarget fallback = failoverConfig == null ? null : fallbackTarget();
        OssTarget first = preferFallback() && fallback != null ? fallback : primary;
        OssTarget second = first.fallback() ? primary : fallback;
        try {
            T r = action.apply(first);
            if (!first.fallback()) {
                markPrimaryUp();
            }
            return r;
        } catch (Exception e1) {
            Throwable real1 = unwrap(e1);
            if (real1 instanceof NotFoundSignal nf) {
                if (second == null || !retryOnNotFound) {
                    throw nf;
                }
                return runSecondOnNotFound(op, second, action, nf);
            }
            boolean conn = isConnectionError(real1);
            if (conn && !first.fallback()) {
                markPrimaryDown();
            }
            if (second == null || !conn) {
                throw wrapFail(op, real1);
            }
            log.warn("[oss-failover] {} 失败，切换到{}: {}", op, second.fallback() ? "备端" : "主端", real1.getMessage());
            try {
                T r = action.apply(second);
                if (!second.fallback()) {
                    markPrimaryUp();
                }
                return r;
            } catch (Exception e2) {
                Throwable real2 = unwrap(e2);
                if (real2 instanceof NotFoundSignal nf2) {
                    throw nf2;
                }
                if (isConnectionError(real2) && !second.fallback()) {
                    markPrimaryDown();
                }
                throw wrapFail(op, real2);
            }
        }
    }

    private <T> T runSecondOnNotFound(String op, OssTarget second, Function<OssTarget, T> action, NotFoundSignal firstNotFound) {
        try {
            T r = action.apply(second);
            if (!second.fallback()) {
                markPrimaryUp();
            }
            return r;
        } catch (Exception e2) {
            Throwable real2 = unwrap(e2);
            if (real2 instanceof NotFoundSignal nf2) {
                throw nf2;
            }
            if (isConnectionError(real2) && !second.fallback()) {
                markPrimaryDown();
            }
            throw wrapFail(op, real2);
        }
    }

    /**
     * 上传文件到 Amazon S3，并返回上传结果
     *
     * @param filePath    本地文件路径
     * @param key         在 Amazon S3 中的对象键
     * @param md5Digest   本地文件的 MD5 哈希值（可选）
     * @param contentType 文件内容类型
     * @return UploadResult 包含上传后的文件信息
     * @throws OssException 如果上传失败，抛出自定义异常
     */
    public UploadResult upload(Path filePath, String key, String md5Digest, String contentType) {
        try {
            return executeWithFailover("上传文件", false, t -> {
                FileUpload fileUpload = t.transferManager().uploadFile(
                    x -> x.putObjectRequest(
                            y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                                .key(key)
                                .contentMD5(StringUtils.isNotEmpty(md5Digest) ? md5Digest : null)
                                .contentType(contentType)
                                .build())
                        .addTransferListener(LoggingTransferListener.create())
                        .source(filePath).build());
                CompletedFileUpload uploadResult = fileUpload.completionFuture().join();
                String eTag = uploadResult.response().eTag();
                // URL 跟随实际写入端，保证预览/下载落到同一实例
                return UploadResult.builder().url(t.baseUrl() + StringUtils.SLASH + key).filename(key).eTag(eTag).build();
            });
        } finally {
            // 无论上传是否成功，最终都会删除临时文件
            FileUtils.del(filePath);
        }
    }

    /**
     * 上传 InputStream 到 Amazon S3
     *
     * @param inputStream 要上传的输入流
     * @param key         在 Amazon S3 中的对象键
     * @param length      输入流的长度
     * @param contentType 文件内容类型
     * @return UploadResult 包含上传后的文件信息
     * @throws OssException 如果上传失败，抛出自定义异常
     */
    public UploadResult upload(InputStream inputStream, String key, Long length, String contentType) {
        // 如果输入流不是 ByteArrayInputStream，则将其读取为字节数组再创建 ByteArrayInputStream
        final ByteArrayInputStream source = inputStream instanceof ByteArrayInputStream bas
            ? bas : new ByteArrayInputStream(IoUtil.readBytes(inputStream));
        return executeWithFailover("上传文件", false, t -> {
            // 重试到备端时流已被读过，先复位（ByteArrayInputStream 支持 reset）
            source.reset();
            // 创建异步请求体（length如果为空会报错）
            BlockingInputStreamAsyncRequestBody body = BlockingInputStreamAsyncRequestBody.builder()
                .contentLength(length)
                .subscribeTimeout(Duration.ofSeconds(resolveUploadSubscribeTimeoutSeconds()))
                .build();

            Upload upload = t.transferManager().upload(
                x -> x.requestBody(body).addTransferListener(LoggingTransferListener.create())
                    .putObjectRequest(
                        y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                            .key(key)
                            .contentType(contentType)
                            .build())
                    .build());

            body.writeInputStream(source);
            CompletedUpload uploadResult = upload.completionFuture().join();
            String eTag = uploadResult.response().eTag();
            return UploadResult.builder().url(t.baseUrl() + StringUtils.SLASH + key).filename(key).eTag(eTag).build();
        });
    }

    /**
     * 下载文件从 Amazon S3 到临时目录
     *
     * @param path 文件在 Amazon S3 中的对象键
     * @return 下载后的文件在本地的临时路径
     * @throws OssException 如果下载失败，抛出自定义异常
     */
    public Path fileDownload(String path) {
        return executeWithFailover("下载文件", true, t -> {
            // 构建临时文件
            Path tempFilePath = FileUtils.createTempFile().toPath();
            try {
                FileDownload downloadFile = t.transferManager().downloadFile(
                    x -> x.getObjectRequest(
                            y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                                .key(removeBaseUrl(path))
                                .build())
                        .addTransferListener(LoggingTransferListener.create())
                        .destination(tempFilePath)
                        .build());
                downloadFile.completionFuture().join();
                return tempFilePath;
            } catch (Exception ex) {
                FileUtils.del(tempFilePath.toFile());
                Throwable real = unwrap(ex);
                if (isNotFound(real)) {
                    throw new NotFoundSignal(real);
                }
                throw ex instanceof RuntimeException re ? re : new RuntimeException(real);
            }
        });
    }

    /**
     * 下载文件从 Amazon S3 到 输出流
     *
     * @param key 文件在 Amazon S3 中的对象键
     * @param out 输出流
     * @param consumer 自定义处理逻辑
     * @throws OssException 如果下载失败，抛出自定义异常
     */
    public void download(String key, OutputStream out, Consumer<Long> consumer) {
        try {
            this.download(key, consumer).writeTo(out);
        } catch (Exception e) {
            throw new OssException("文件下载失败，错误信息:[" + e.getMessage() + "]");
        }
    }

    /**
     * 下载文件从 Amazon S3 到 输出流
     *
     * @param key 文件在 Amazon S3 中的对象键
     * @param contentLengthConsumer 文件大小消费者函数
     * @return 写出订阅器
     * @throws OssException 如果下载失败，抛出自定义异常
     */
    public WriteOutSubscriber<OutputStream> download(String key, Consumer<Long> contentLengthConsumer) {
        return executeWithFailover("文件下载", true, t -> {
            try {
                DownloadRequest<ResponsePublisher<GetObjectResponse>> publisherDownloadRequest = DownloadRequest.builder()
                    .getObjectRequest(y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                        .key(key)
                        .build())
                    .addTransferListener(LoggingTransferListener.create())
                    .responseTransformer(AsyncResponseTransformer.toPublisher())
                    .build();

                Download<ResponsePublisher<GetObjectResponse>> publisherDownload = t.transferManager().download(publisherDownloadRequest);
                ResponsePublisher<GetObjectResponse> publisher = publisherDownload.completionFuture().join().result();
                Optional.ofNullable(contentLengthConsumer)
                    .ifPresent(lengthConsumer -> lengthConsumer.accept(publisher.response().contentLength()));

                return (WriteOutSubscriber<OutputStream>) out -> {
                    try(WritableByteChannel channel = Channels.newChannel(out)){
                        publisher.subscribe(byteBuffer -> {
                            while (byteBuffer.hasRemaining()) {
                                try {
                                    channel.write(byteBuffer);
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                            }
                        }).join();
                    }
                };
            } catch (Exception ex) {
                Throwable real = unwrap(ex);
                if (isNotFound(real)) {
                    throw new NotFoundSignal(real);
                }
                throw ex instanceof RuntimeException re ? re : new RuntimeException(real);
            }
        });
    }

    /**
     * 删除云存储服务中指定路径下文件
     *
     * @param path 指定路径
     */
    public void delete(String path) {
        executeWithFailover("删除文件", false, t -> {
            // join 等待结果，连接失败才能触发备端切换
            t.client().deleteObject(
                x -> x.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                    .key(removeBaseUrl(path))
                    .build()).join();
            return null;
        });
    }

    /**
     * 返回 OSS 配置中的对象键前缀，供调用方拼接自定义对象路径（如 RPM 存储路径构建）。
     */
    public String getPrefix() {
        return properties.getPrefix();
    }

    /**
     * 判断对象是否已存在（用于同名避让）。
     *
     * @param key 对象键
     * @return 对象存在返回 true；不存在（404）或 key 为空返回 false
     * @throws OssException 网络、鉴权等非 404 错误时快速失败，避免误判为不存在导致覆盖
     */
    public boolean exists(String key) {
        if (StringUtils.isBlank(key)) {
            return false;
        }
        OssTarget primary = primaryTarget();
        OssTarget fallback = failoverConfig == null ? null : fallbackTarget();
        // 健康端优先；任一端命中即 true，答 404 端继续看下一端
        OssTarget[] order = fallback == null
            ? new OssTarget[] {primary}
            : (preferFallback() ? new OssTarget[] {fallback, primary} : new OssTarget[] {primary, fallback});
        boolean anyAnswered = false;
        OssException lastConn = null;
        for (OssTarget t : order) {
            try {
                t.client().headObject(b -> b.bucket(t.fallback() ? failoverBucket() : properties.getBucketName()).key(key)).join();
                if (!t.fallback()) {
                    markPrimaryUp();
                }
                return true;
            } catch (Exception ex) {
                Throwable real = unwrap(ex);
                if (isNotFound(real)) {
                    anyAnswered = true;
                    continue;
                }
                if (isConnectionError(real)) {
                    if (!t.fallback()) {
                        markPrimaryDown();
                    }
                    log.warn("[oss-failover] 检查对象是否存在-端不可用 key={} fallback={} msg={}", key, t.fallback(), real.getMessage());
                    lastConn = wrapFail("检查对象是否存在", real);
                    continue;
                }
                throw wrapFail("检查对象是否存在", real);
            }
        }
        // 至少一端明确答「不存在」→ false；所有端都连不上 → 报错（避免误判不存在导致覆盖）
        if (anyAnswered) {
            return false;
        }
        if (lastConn != null) {
            throw lastConn;
        }
        return false;
    }

    /**
     * 同桶内复制对象（用于存量迁移等场景）。
     * <p>显式指定 SSE-S3，确保在已开启桶默认加密的 MinIO 上 copy 结果仍落密
     * （部分兼容实现对跨对象 copy 不会自动继承默认加密）。</p>
     *
     * @param sourceKey 源对象键
     * @param destKey   目标对象键
     * @throws OssException 复制失败时抛出
     */
    public void copy(String sourceKey, String destKey) {
        executeWithFailover("复制文件", false, t -> {
            t.client().copyObject(b -> b
                .sourceBucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                .sourceKey(sourceKey)
                .destinationBucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                .destinationKey(destKey)
                .serverSideEncryption(ServerSideEncryption.AES256)
                .build()).join();
            return null;
        });
    }

    /**
     * 获取对象内容长度（字节）。
     *
     * @param key 对象键
     * @return 内容长度
     * @throws OssException 对象不存在或查询失败时抛出
     */
    public Long contentLength(String key) {
        if (StringUtils.isBlank(key)) {
            throw new OssException("对象键不能为空");
        }
        try {
            return executeWithFailover("获取对象大小", true, t -> {
                try {
                    HeadObjectResponse response = t.client().headObject(
                        b -> b.bucket(t.fallback() ? failoverBucket() : properties.getBucketName()).key(key)).join();
                    return response.contentLength();
                } catch (Exception ex) {
                    Throwable real = unwrap(ex);
                    if (isNotFound(real)) {
                        throw new NotFoundSignal(real);
                    }
                    throw ex instanceof RuntimeException re ? re : new RuntimeException(real);
                }
            });
        } catch (NotFoundSignal nf) {
            throw new OssException("对象不存在:[" + key + "]");
        }
    }

    /**
     * 创建下载请求的预签名URL
     *
     * @param objectKey   对象KEY
     * @param expiredTime 链接授权到期时间
     */
    public String createPresignedGetUrl(String objectKey, Duration expiredTime) {
        // 预签名不走网络：按健康状态选端（主端熔断期内用备端签发）
        OssTarget t = preferFallback() ? fallbackTarget() : primaryTarget();
        URL url = t.presigner().presignGetObject(
                x -> x.signatureDuration(expiredTime)
                    .getObjectRequest(
                        y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                            .key(objectKey)
                            .build())
                    .build())
            .url();
        return url.toExternalForm();
    }

    /**
     * 创建上传请求的预签名URL
     *
     * @param objectKey   对象KEY
     * @param expiredTime 链接授权到期时间
     * @param metadata 元数据
     */
    public String createPresignedPutUrl(String objectKey, Duration expiredTime, Map<String, String> metadata) {
        // 预签名不走网络：按健康状态选端（主端熔断期内用备端签发）
        OssTarget t = preferFallback() ? fallbackTarget() : primaryTarget();
        URL url = t.presigner().presignPutObject(
                x -> x.signatureDuration(expiredTime)
                    .putObjectRequest(
                        y -> y.bucket(t.fallback() ? failoverBucket() : properties.getBucketName())
                            .key(objectKey)
                            .metadata(metadata)
                            .build())
                    .build())
            .url();
        return url.toExternalForm();
    }

    /**
     * 上传 byte[] 数据到 Amazon S3，使用指定的后缀构造对象键。
     *
     * @param data   要上传的 byte[] 数据
     * @param suffix 对象键的后缀
     * @return UploadResult 包含上传后的文件信息
     * @throws OssException 如果上传失败，抛出自定义异常
     */
    public UploadResult uploadSuffix(byte[] data, String suffix, String contentType) {
        Path tempFile = FileUtils.createTempFile().toPath();
        try {
            Files.write(tempFile, data);
            return upload(tempFile, getPath(properties.getPrefix(), suffix), null, contentType);
        } catch (IOException e) {
            throw new OssException("上传文件失败，请检查配置信息:[" + e.getMessage() + "]");
        } finally {
            FileUtils.del(tempFile);
        }
    }

    /**
     * 上传 InputStream 到 Amazon S3，使用指定的后缀构造对象键。
     *
     * @param inputStream 要上传的输入流
     * @param suffix      对象键的后缀
     * @param length      输入流的长度
     * @return UploadResult 包含上传后的文件信息
     * @throws OssException 如果上传失败，抛出自定义异常
     */
    public UploadResult uploadSuffix(InputStream inputStream, String suffix, Long length, String contentType) {
        return upload(inputStream, getPath(properties.getPrefix(), suffix), length, contentType);
    }

    /**
     * 上传文件到 Amazon S3，使用指定的后缀构造对象键
     *
     * @param file   要上传的文件
     * @param suffix 对象键的后缀
     * @return UploadResult 包含上传后的文件信息
     * @throws OssException 如果上传失败，抛出自定义异常
     */
    public UploadResult uploadSuffix(File file, String suffix) {
        return upload(file.toPath(), getPath(properties.getPrefix(), suffix), null, FileUtils.getMimeType(suffix));
    }

    /**
     * 获取文件输入流
     *
     * @param path 完整文件路径
     * @return 输入流
     */
    public InputStream getObjectContent(String path) throws IOException {
        // 下载文件到临时目录
        Path tempFilePath = fileDownload(path);
        // 创建输入流
        InputStream inputStream = Files.newInputStream(tempFilePath);
        // 删除临时文件
        FileUtils.del(tempFilePath);
        // 返回对象内容的输入流
        return inputStream;
    }

    /**
     * 获取 S3 客户端的终端点 URL
     *
     * @return 终端点 URL
     */
    public String getEndpoint() {
        // 根据配置文件中的是否使用 HTTPS，设置协议头部
        String header = getIsHttps();
        // 拼接协议头部和终端点，得到完整的终端点 URL
        return header + properties.getEndpoint();
    }

    /**
     * 获取 S3 客户端的终端点 URL（自定义域名）
     *
     * @return 终端点 URL
     */
    public String getDomain() {
        // 从配置中获取域名、终端点、是否使用 HTTPS 等信息
        String domain = properties.getDomain();
        String endpoint = properties.getEndpoint();
        String header = getIsHttps();

        // 如果是云服务商，直接返回域名或终端点
        if (StringUtils.containsAny(endpoint, OssConstant.CLOUD_SERVICE)) {
            return StringUtils.isNotEmpty(domain) ? header + domain : header + endpoint;
        }

        // 如果是 MinIO，处理域名并返回
        if (StringUtils.isNotEmpty(domain)) {
            return domain.startsWith(Constants.HTTPS) || domain.startsWith(Constants.HTTP) ? domain : header + domain;
        }

        // 返回终端点
        return header + endpoint;
    }

    /**
     * 根据传入的 region 参数返回相应的 AWS 区域
     * 如果 region 参数非空，使用 Region.of 方法创建并返回对应的 AWS 区域对象
     * 如果 region 参数为空，返回一个默认的 AWS 区域（例如，us-east-1），作为广泛支持的区域
     *
     * @return 对应的 AWS 区域对象，或者默认的广泛支持的区域（us-east-1）
     */
    public Region of() {
        //AWS 区域字符串
        String region = properties.getRegion();
        // 如果 region 参数非空，使用 Region.of 方法创建对应的 AWS 区域对象，否则返回默认区域
        return StringUtils.isNotEmpty(region) ? Region.of(region) : Region.US_EAST_1;
    }

    /**
     * 获取云存储服务的URL
     *
     * @return 文件路径
     */
    public String getUrl() {
        String domain = properties.getDomain();
        String endpoint = properties.getEndpoint();
        String header = getIsHttps();
        // 云服务商直接返回
        if (StringUtils.containsAny(endpoint, OssConstant.CLOUD_SERVICE)) {
            return header + (StringUtils.isNotEmpty(domain) ? domain : properties.getBucketName() + "." + endpoint);
        }
        // MinIO 单独处理
        if (StringUtils.isNotEmpty(domain)) {
            // 如果 domain 以 "https://" 或 "http://" 开头
            return (domain.startsWith(Constants.HTTPS) || domain.startsWith(Constants.HTTP)) ?
                domain + StringUtils.SLASH + properties.getBucketName() : header + domain + StringUtils.SLASH + properties.getBucketName();
        }
        return header + endpoint + StringUtils.SLASH + properties.getBucketName();
    }

    /**
     * 生成一个符合特定规则的、唯一的文件路径。通过使用日期、UUID、前缀和后缀等元素的组合，确保了文件路径的独一无二性
     *
     * @param prefix 前缀
     * @param suffix 后缀
     * @return 文件路径
     */
    public String getPath(String prefix, String suffix) {
        // 生成uuid
        String uuid = IdUtil.fastSimpleUUID();
        // 生成日期路径
        String datePath = DateUtils.datePath();
        // 拼接路径
        String path = StringUtils.isNotEmpty(prefix) ?
            prefix + StringUtils.SLASH + datePath + StringUtils.SLASH + uuid : datePath + StringUtils.SLASH + uuid;
        return path + suffix;
    }

    /**
     * 移除路径中的基础URL部分，得到相对路径（主端/备端前缀都会剥离）
     *
     * @param path 完整的路径，包括基础URL和相对路径
     * @return 去除基础URL后的相对路径
     */
    public String removeBaseUrl(String path) {
        String result = path.replace(getUrl() + StringUtils.SLASH, "");
        if (failoverConfig != null && result.startsWith(Constants.HTTP)) {
            OssTarget fb = fallbackTarget();
            result = result.replace(fb.baseUrl() + StringUtils.SLASH, "");
        }
        return result;
    }

    /**
     * 服务商
     */
    public String getConfigKey() {
        return configKey;
    }

    /**
     * 获取是否使用 HTTPS 的配置，并返回相应的协议头部。
     *
     * @return 协议头部，根据是否使用 HTTPS 返回 "https://" 或 "http://"
     */
    public String getIsHttps() {
        return OssConstant.IS_HTTPS.equals(properties.getIsHttps()) ? Constants.HTTPS : Constants.HTTP;
    }

    /**
     * 检查配置是否相同
     */
    public boolean checkPropertiesSame(OssProperties properties) {
        return this.properties.equals(properties);
    }

    /**
     * 上传超时时间优先级：
     * 单个OSS配置 > 全局配置 > 默认值
     */
    private long resolveUploadSubscribeTimeoutSeconds() {
        Long timeout = properties.getUploadSubscribeTimeoutSeconds();
        if (timeout == null || timeout <= 0) {
            timeout = SpringUtils.getProperty(
                GLOBAL_UPLOAD_SUBSCRIBE_TIMEOUT_KEY,
                Long.class,
                DEFAULT_UPLOAD_SUBSCRIBE_TIMEOUT_SECONDS
            );
        }
        if (timeout == null || timeout <= 0) {
            return DEFAULT_UPLOAD_SUBSCRIBE_TIMEOUT_SECONDS;
        }
        return timeout;
    }

    /**
     * 获取当前桶权限类型
     *
     * @return 当前桶权限类型code
     */
    public AccessPolicyType getAccessPolicy() {
        return AccessPolicyType.getByType(properties.getAccessPolicy());
    }

    /**
     * 是否为公有云 OSS（阿里云/腾讯云/七牛等）；MinIO 等自建存储返回 false。
     */
    public boolean isCloudService() {
        return StringUtils.containsAny(properties.getEndpoint(), OssConstant.CLOUD_SERVICE);
    }

    /**
     * 是否配置了故障转移备端。
     */
    public boolean hasFailover() {
        return failoverConfig != null;
    }

    /**
     * 当前是否处于主端熔断期（优先走备端）。
     */
    public boolean isPrimaryDown() {
        return preferFallback();
    }

}
