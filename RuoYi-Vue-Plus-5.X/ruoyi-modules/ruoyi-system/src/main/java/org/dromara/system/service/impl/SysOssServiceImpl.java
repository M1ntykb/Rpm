package org.dromara.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.CacheNames;
import org.dromara.common.core.domain.dto.OssDTO;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.OssService;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.entity.UploadResult;
import org.dromara.common.oss.enums.AccessPolicyType;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.system.config.properties.KkFileViewProperties;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.bo.SysOssBo;
import org.dromara.system.domain.dto.OssPreviewTokenPayload;
import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.mapper.SysOssMapper;
import org.dromara.system.service.ISysOssContentPreviewProvider;
import org.dromara.system.service.ISysOssService;
import org.dromara.system.service.OssPreviewTokenService;
import org.dromara.common.tenant.helper.TenantHelper;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Base64;

/**
 * 文件上传 服务层实现
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Service
@Slf4j
public class SysOssServiceImpl implements ISysOssService, OssService {

    /**
     * 私有桶 / MinIO 预签名 URL 默认有效期（秒）。
     * MinIO 桶通常未配置匿名读，直链在浏览器 img 标签中会 403。
     */
    private static final long DEFAULT_PRESIGN_DURATION_SECONDS = 86400L;
    private static final String PRESIGN_DURATION_KEY = "oss.presign-duration-seconds";

    /**
     * 在线预览/解析最大文件大小（50MB）。
     * <p>超过此阈值的文件走下载而非预览，避免全量读入 {@link ByteArrayOutputStream} 导致 OOM。
     */
    private static final long PREVIEW_MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    /**
     * kkFileView 可预览后缀（不含点，小写）
     */
    private static final Set<String> PREVIEWABLE_SUFFIXES = Set.of(
        "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "pdf",
        "png", "jpg", "jpeg", "gif", "bmp", "webp", "csv", "md"
    );

    private static final Set<String> NATIVE_IMAGE_SUFFIXES = Set.of(
        "png", "jpg", "jpeg", "gif", "bmp", "webp"
    );

    /** 走 content-text 的后缀（与 RpmOssContentPreviewProvider 文本集对齐的可预览子集） */
    private static final Set<String> TEXT_CONTENT_PREVIEW_SUFFIXES = Set.of("txt", "csv", "md");

    private final SysOssMapper baseMapper;
    private final KkFileViewProperties kkFileViewProperties;
    private final OssPreviewTokenService ossPreviewTokenService;
    private final ObjectProvider<ISysOssContentPreviewProvider> contentPreviewProvider;

    /**
     * 查询OSS对象存储列表
     *
     * @param bo        OSS对象存储分页查询对象
     * @param pageQuery 分页查询实体类
     * @return 结果
     */
    @Override
    public TableDataInfo<SysOssVo> queryPageList(SysOssBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<SysOss> lqw = buildQueryWrapper(bo);
        Page<SysOssVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        List<SysOssVo> filterResult = StreamUtils.toList(result.getRecords(), this::matchingUrl);
        result.setRecords(filterResult);
        return TableDataInfo.build(result);
    }

    /**
     * 根据一组 ossIds 获取对应的 SysOssVo 列表
     *
     * @param ossIds 一组文件在数据库中的唯一标识集合
     * @return 包含 SysOssVo 对象的列表
     */
    @Override
    public List<SysOssVo> listByIds(Collection<Long> ossIds) {
        List<SysOssVo> list = new ArrayList<>();
        SysOssServiceImpl ossService = SpringUtils.getAopProxy(this);
        for (Long id : ossIds) {
            SysOssVo vo = ossService.getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    list.add(this.matchingUrl(vo));
                } catch (Exception ex) {
                    // OSS 异常无法连接时将原始数据返回，但需记录便于排查
                    log.warn("oss matchingUrl failed in listByIds, fallback to raw vo: ossId={} msg={}",
                        id, ex.getMessage());
                    list.add(vo);
                }
            }
        }
        return list;
    }

    /**
     * 根据一组 ossIds 获取对应文件的 URL 列表
     *
     * @param ossIds 以逗号分隔的 ossId 字符串
     * @return 以逗号分隔的文件 URL 字符串
     */
    @Override
    public String selectUrlByIds(String ossIds) {
        List<String> list = new ArrayList<>();
        SysOssServiceImpl ossService = SpringUtils.getAopProxy(this);
        for (Long id : StringUtils.splitTo(ossIds, Convert::toLong)) {
            SysOssVo vo = ossService.getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    list.add(this.matchingUrl(vo).getUrl());
                } catch (Exception ex) {
                    log.warn("oss matchingUrl failed in selectUrlByIds, fallback to raw url: ossId={} msg={}",
                        id, ex.getMessage());
                    list.add(vo.getUrl());
                }
            }
        }
        return StringUtils.joinComma(list);
    }

    @Override
    public List<OssDTO> selectByIds(String ossIds) {
        List<OssDTO> list = new ArrayList<>();
        for (Long id : StringUtils.splitTo(ossIds, Convert::toLong)) {
            SysOssVo vo = SpringUtils.getAopProxy(this).getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    vo.setUrl(this.matchingUrl(vo).getUrl());
                    list.add(BeanUtil.toBean(vo, OssDTO.class));
                } catch (Exception ex) {
                    log.warn("oss matchingUrl failed in selectByIds, fallback to raw url: ossId={} msg={}",
                        id, ex.getMessage());
                    list.add(BeanUtil.toBean(vo, OssDTO.class));
                }
            }
        }
        return list;
    }

    private LambdaQueryWrapper<SysOss> buildQueryWrapper(SysOssBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<SysOss> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getFileName()), SysOss::getFileName, bo.getFileName());
        lqw.like(StringUtils.isNotBlank(bo.getOriginalName()), SysOss::getOriginalName, bo.getOriginalName());
        lqw.eq(StringUtils.isNotBlank(bo.getFileSuffix()), SysOss::getFileSuffix, bo.getFileSuffix());
        lqw.eq(StringUtils.isNotBlank(bo.getUrl()), SysOss::getUrl, bo.getUrl());
        lqw.between(params.get("beginCreateTime") != null && params.get("endCreateTime") != null,
            SysOss::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));
        lqw.eq(ObjectUtil.isNotNull(bo.getCreateBy()), SysOss::getCreateBy, bo.getCreateBy());
        lqw.eq(StringUtils.isNotBlank(bo.getService()), SysOss::getService, bo.getService());
        lqw.orderByAsc(SysOss::getOssId);
        return lqw;
    }

    /**
     * 根据 ossId 从缓存或数据库中获取 SysOssVo 对象
     *
     * @param ossId 文件在数据库中的唯一标识
     * @return SysOssVo 对象，包含文件信息
     */
    @Cacheable(cacheNames = CacheNames.SYS_OSS, key = "#ossId")
    @Override
    public SysOssVo getById(Long ossId) {
        return baseMapper.selectVoById(ossId);
    }


    /**
     * 文件下载方法，支持一次性下载完整文件
     *
     * @param ossId    OSS对象ID
     * @param response HttpServletResponse对象，用于设置响应头和向客户端发送文件内容
     */
    @Override
    public void download(Long ossId, HttpServletResponse response) throws IOException {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        FileUtils.setAttachmentResponseHeader(response, sysOss.getOriginalName());
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE + "; charset=UTF-8");
        OssClient storage = OssFactory.instance(sysOss.getService());
        storage.download(sysOss.getFileName(), response.getOutputStream(), response::setContentLengthLong);
    }

    @Override
    public SysOssPreviewVo preview(Long ossId) {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        String normalizedSuffix = normalizePreviewSuffix(sysOss.getFileSuffix());
        if (!PREVIEWABLE_SUFFIXES.contains(normalizedSuffix)) {
            throw new ServiceException("该文件类型不支持在线预览");
        }
        // 文件大小校验：纯文本预览需全量读入内存，Office/PDF 经 kkFileView 也由后端流式中转，过大文件直接拒绝预览
        assertPreviewFileSize(sysOss);

        SysOssPreviewVo previewVo = new SysOssPreviewVo();
        previewVo.setOriginalName(sysOss.getOriginalName());
        previewVo.setFileSuffix(sysOss.getFileSuffix());

        if (NATIVE_IMAGE_SUFFIXES.contains(normalizedSuffix)) {
            previewVo.setPreviewMode("native-image");
            previewVo.setNativeUrl(this.matchingUrl(sysOss).getUrl());
            return previewVo;
        }

        // 纯文本类先走 content-text（仅对这些后缀下载字节，避免 Office/PDF 误全量读入）
        ISysOssContentPreviewProvider provider = contentPreviewProvider.getIfAvailable();
        byte[] cachedBytes = null;
        if (provider != null && TEXT_CONTENT_PREVIEW_SUFFIXES.contains(normalizedSuffix)) {
            cachedBytes = downloadOssBytes(sysOss);
            if (provider.tryFillPreview(sysOss, normalizedSuffix, cachedBytes, previewVo)) {
                return previewVo;
            }
        }

        // 优先 kkFileView（保留原版式）；未启用/未配置/失败时回退 Office→HTML
        if (kkFileViewProperties.isEnabled() && StringUtils.isNotBlank(kkFileViewProperties.getBaseUrl())) {
            try {
                fillKkFileViewPreview(previewVo, sysOss, normalizedSuffix);
                previewVo.setPreviewMode("kkfileview");
                return previewVo;
            } catch (ServiceException ex) {
                log.warn("kkFileView preview failed, try office html fallback ossId={} suffix={} msg={}",
                    ossId, normalizedSuffix, ex.getMessage());
            }
        }

        if (provider != null) {
            if (cachedBytes == null) {
                cachedBytes = downloadOssBytes(sysOss);
            }
            if (provider.tryFillOfficeHtmlPreview(sysOss, normalizedSuffix, cachedBytes, previewVo)) {
                return previewVo;
            }
        }

        if (!kkFileViewProperties.isEnabled()) {
            throw new ServiceException("附件在线预览未启用，且该文件类型不支持文档识别回退");
        }
        if (StringUtils.isBlank(kkFileViewProperties.getBaseUrl())) {
            throw new ServiceException("kkFileView 服务地址未配置，且该文件类型不支持文档识别回退");
        }
        throw new ServiceException("附件在线预览不可用，请下载后查看");
    }

    private void fillKkFileViewPreview(SysOssPreviewVo previewVo, SysOssVo sysOss, String normalizedSuffix) {
        String baseUrl = kkFileViewProperties.getBaseUrl();
        if (StringUtils.isNotBlank(baseUrl) && baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        if (StringUtils.isBlank(baseUrl)) {
            throw new ServiceException("kkFileView 服务地址未配置");
        }
        String previewFileName = resolvePreviewFileName(sysOss.getOriginalName(), sysOss.getFileSuffix());
        String originUrl = buildPreviewOriginUrl(sysOss, previewFileName);
        String encodedUrl = Base64.getEncoder().encodeToString(originUrl.getBytes(StandardCharsets.UTF_8));
        StringBuilder previewUrl = new StringBuilder(baseUrl)
            .append("/onlinePreview?url=")
            .append(URLEncoder.encode(encodedUrl, StandardCharsets.UTF_8));
        appendPreviewQueryParams(previewUrl, previewFileName, StringUtils.isNotBlank(kkFileViewProperties.getStreamBaseUrl()));
        previewVo.setPreviewUrl(previewUrl.toString());
    }

    private byte[] downloadOssBytes(SysOssVo sysOss) {
        OssClient storage = OssFactory.instance(sysOss.getService());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        storage.download(sysOss.getFileName(), out, null);
        return out.toByteArray();
    }

    /**
     * 校验预览文件大小：解析 {@code sysOss.ext1} JSON 中的 {@link SysOssExt#getFileSize()}，
     * 超过 {@link #PREVIEW_MAX_FILE_SIZE_BYTES} 抛 {@link ServiceException}，引导用户走下载。
     * <p>ext1 为空或 fileSize 为 null 时跳过校验（向后兼容旧数据），由后续下载流程兜底。
     */
    private void assertPreviewFileSize(SysOssVo sysOss) {
        String ext1 = sysOss.getExt1();
        if (StringUtils.isBlank(ext1)) {
            return;
        }
        try {
            SysOssExt ext = JsonUtils.parseObject(ext1, SysOssExt.class);
            if (ext == null || ext.getFileSize() == null) {
                return;
            }
            long size = ext.getFileSize();
            if (size > PREVIEW_MAX_FILE_SIZE_BYTES) {
                throw new ServiceException("文件过大(>50MB)，请下载后查看");
            }
        } catch (ServiceException se) {
            throw se;
        } catch (Exception ex) {
            // ext1 JSON 解析失败不阻断预览，仅记录；后续下载流程会自然报错
            log.warn("oss preview file size check skipped, parse ext1 failed ossId={} msg={}",
                sysOss.getOssId(), ex.getMessage());
        }
    }

    private String normalizePreviewSuffix(String fileSuffix) {
        if (StringUtils.isBlank(fileSuffix)) {
            return "";
        }
        String normalized = fileSuffix.trim().toLowerCase();
        if (normalized.startsWith(".")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    @Override
    public void previewStream(Long ossId, String token, HttpServletResponse response) throws IOException {
        OssPreviewTokenPayload payload = ossPreviewTokenService.consumeToken(token, ossId);
        if (TenantHelper.isEnable() && StringUtils.isNotBlank(payload.getTenantId())) {
            try {
                TenantHelper.dynamic(payload.getTenantId(), () -> {
                    try {
                        streamOssForPreview(ossId, response);
                    } catch (IOException e) {
                        throw new ServiceException("预览文件读取失败: " + e.getMessage());
                    }
                });
            } catch (ServiceException e) {
                throw e;
            }
            return;
        }
        streamOssForPreview(ossId, response);
    }

    private void streamOssForPreview(Long ossId, HttpServletResponse response) throws IOException {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        String contentType = resolvePreviewContentType(sysOss.getFileSuffix());
        response.setContentType(contentType);
        response.setHeader("Content-Disposition", "inline; filename=" + URLEncoder.encode(sysOss.getOriginalName(), StandardCharsets.UTF_8));
        OssClient storage = OssFactory.instance(sysOss.getService());
        storage.download(sysOss.getFileName(), response.getOutputStream(), response::setContentLengthLong);
    }

    private String buildPreviewOriginUrl(SysOssVo sysOss, String previewFileName) {
        String streamBaseUrl = kkFileViewProperties.getStreamBaseUrl();
        if (StringUtils.isNotBlank(streamBaseUrl)) {
            if (streamBaseUrl.endsWith("/")) {
                streamBaseUrl = streamBaseUrl.substring(0, streamBaseUrl.length() - 1);
            }
            String token = ossPreviewTokenService.createToken(sysOss.getOssId(), TenantHelper.getTenantId());
            return streamBaseUrl + "/resource/oss/preview/stream/" + sysOss.getOssId()
                + "?token=" + token
                + "&fullfilename=" + URLEncoder.encode(previewFileName, StandardCharsets.UTF_8);
        }
        SysOssVo freshOss = this.matchingUrl(sysOss);
        return buildOriginUrlForPreview(freshOss.getUrl(), previewFileName);
    }

    private void appendPreviewQueryParams(StringBuilder previewUrl, String previewFileName, boolean useStreamSource) {
        if (useStreamSource) {
            // 后端流式地址 kkFileView 可直接访问，无需 kkagent
        } else if (kkFileViewProperties.isKkagent()) {
            previewUrl.append("&kkagent=true");
        }
        if (kkFileViewProperties.isForceUpdatedCache()) {
            previewUrl.append("&forceUpdatedCache=true");
        }
        String officePreviewType = kkFileViewProperties.getOfficePreviewType();
        if (StringUtils.isNotBlank(officePreviewType) && isOfficePreviewSuffix(previewFileName)) {
            previewUrl.append("&officePreviewType=")
                .append(URLEncoder.encode(officePreviewType.trim(), StandardCharsets.UTF_8));
        }
        if (StringUtils.isNotBlank(kkFileViewProperties.getWatermarkTxt())) {
            previewUrl.append("&watermarkTxt=")
                .append(URLEncoder.encode(kkFileViewProperties.getWatermarkTxt(), StandardCharsets.UTF_8));
        }
    }

    private boolean isOfficePreviewSuffix(String previewFileName) {
        if (StringUtils.isBlank(previewFileName)) {
            return false;
        }
        int dotIndex = previewFileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex >= previewFileName.length() - 1) {
            return false;
        }
        String suffix = previewFileName.substring(dotIndex + 1).toLowerCase();
        return Set.of("doc", "docx", "xls", "xlsx", "ppt", "pptx", "wps", "et", "dps").contains(suffix);
    }

    private String resolvePreviewContentType(String fileSuffix) {
        if (StringUtils.isBlank(fileSuffix)) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        String suffix = fileSuffix.trim().toLowerCase();
        if (suffix.startsWith(".")) {
            suffix = suffix.substring(1);
        }
        return switch (suffix) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "txt" -> "text/plain;charset=UTF-8";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "bmp" -> "image/bmp";
            case "webp" -> "image/webp";
            default -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
        };
    }

    private boolean isPreviewableSuffix(String fileSuffix) {
        return PREVIEWABLE_SUFFIXES.contains(normalizePreviewSuffix(fileSuffix));
    }

    /**
     * 为 kkFileView 构造原始文件 URL。
     * 始终附加 fullfilename，避免 kkagent 代理后无法从 URL 识别 Office 等类型而误判为 PDF。
     */
    private String buildOriginUrlForPreview(String fileUrl, String previewFileName) {
        if (StringUtils.isBlank(fileUrl) || StringUtils.isBlank(previewFileName)) {
            return fileUrl;
        }
        if (fileUrl.contains("fullfilename=")) {
            return fileUrl;
        }
        String separator = fileUrl.contains("?") ? "&" : "?";
        return fileUrl + separator + "fullfilename=" + URLEncoder.encode(previewFileName, StandardCharsets.UTF_8);
    }

    private String resolvePreviewFileName(String originalName, String fileSuffix) {
        if (StringUtils.isBlank(originalName) && StringUtils.isBlank(fileSuffix)) {
            return null;
        }
        if (StringUtils.isBlank(originalName)) {
            String suffix = fileSuffix.trim();
            if (!suffix.startsWith(".")) {
                suffix = "." + suffix;
            }
            return "file" + suffix;
        }
        if (StringUtils.isBlank(fileSuffix)) {
            return originalName;
        }
        String suffix = fileSuffix.trim().toLowerCase();
        if (!suffix.startsWith(".")) {
            suffix = "." + suffix;
        }
        if (originalName.toLowerCase().endsWith(suffix)) {
            return originalName;
        }
        return originalName + suffix;
    }

    /**
     * 上传 MultipartFile 到对象存储服务，并保存文件信息到数据库
     *
     * @param file 要上传的 MultipartFile 对象
     * @return 上传成功后的 SysOssVo 对象，包含文件信息
     * @throws ServiceException 如果上传过程中发生异常，则抛出 ServiceException 异常
     */
    @Override
    public SysOssVo upload(MultipartFile file) {
        if (ObjectUtil.isNull(file) || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        String originalfileName = file.getOriginalFilename();
        String suffix = StringUtils.substring(originalfileName, originalfileName.lastIndexOf("."), originalfileName.length());
        OssClient storage = OssFactory.instance();
        UploadResult uploadResult;
        try {
            uploadResult = storage.uploadSuffix(file.getBytes(), suffix, file.getContentType());
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
        SysOssExt ext1 = new SysOssExt();
        ext1.setFileSize(file.getSize());
        ext1.setContentType(file.getContentType());
        // 保存文件信息
        return buildResultEntity(originalfileName, suffix, storage.getConfigKey(), uploadResult, ext1);
    }

    @Override
    public SysOssVo upload(MultipartFile file, String objectKey) {
        if (ObjectUtil.isNull(file) || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        if (StringUtils.isBlank(objectKey)) {
            throw new ServiceException("对象存储路径不能为空");
        }
        String originalfileName = file.getOriginalFilename();
        if (StringUtils.isBlank(originalfileName)) {
            throw new ServiceException("原始文件名不能为空");
        }
        int dot = originalfileName.lastIndexOf(".");
        String suffix = dot >= 0
            ? StringUtils.substring(originalfileName, dot, originalfileName.length())
            : "";
        OssClient storage = OssFactory.instance();
        UploadResult uploadResult;
        try {
            uploadResult = storage.upload(file.getInputStream(), objectKey, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
        SysOssExt ext1 = new SysOssExt();
        ext1.setFileSize(file.getSize());
        ext1.setContentType(file.getContentType());
        return buildResultEntity(originalfileName, suffix, storage.getConfigKey(), uploadResult, ext1);
    }

    /**
     * 上传文件到对象存储服务，并保存文件信息到数据库
     *
     * @param file 要上传的文件对象
     * @return 上传成功后的 SysOssVo 对象，包含文件信息
     */
    @Override
    public SysOssVo upload(File file) {
        if (ObjectUtil.isNull(file) || !file.isFile() || file.length() <= 0) {
            throw new ServiceException("上传文件不能为空");
        }
        String originalfileName = file.getName();
        String suffix = StringUtils.substring(originalfileName, originalfileName.lastIndexOf("."), originalfileName.length());
        OssClient storage = OssFactory.instance();
        long length = file.length();
        UploadResult uploadResult = storage.uploadSuffix(file, suffix);
        SysOssExt ext1 = new SysOssExt();
        ext1.setFileSize(length);
        // 保存文件信息
        return buildResultEntity(originalfileName, suffix, storage.getConfigKey(), uploadResult, ext1);
    }

    @NotNull
    private SysOssVo buildResultEntity(String originalfileName, String suffix, String configKey, UploadResult uploadResult, SysOssExt ext1) {
        SysOss oss = new SysOss();
        oss.setUrl(uploadResult.getUrl());
        oss.setFileSuffix(suffix);
        oss.setFileName(uploadResult.getFilename());
        oss.setOriginalName(originalfileName);
        oss.setService(configKey);
        oss.setExt1(JsonUtils.toJsonString(ext1));
        baseMapper.insert(oss);
        SysOssVo sysOssVo = MapstructUtils.convert(oss, SysOssVo.class);
        return this.matchingUrl(sysOssVo);
    }

    @CacheEvict(cacheNames = CacheNames.SYS_OSS, key = "#ossId")
    @Override
    public void updateObjectKey(Long ossId, String objectKey, String url) {
        SysOss oss = baseMapper.selectById(ossId);
        if (ObjectUtil.isNull(oss)) {
            throw new ServiceException("文件数据不存在!");
        }
        oss.setFileName(objectKey);
        oss.setUrl(url);
        baseMapper.updateById(oss);
    }

    /**
     * 删除OSS对象存储
     *
     * @param ids     OSS对象ID串
     * @param isValid 判断是否需要校验
     * @return 结果
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (isValid) {
            // 做一些业务上的校验,判断是否需要校验
        }
        List<SysOss> list = baseMapper.selectByIds(ids);
        for (SysOss sysOss : list) {
            OssClient storage = OssFactory.instance(sysOss.getService());
            storage.delete(sysOss.getUrl());
        }
        return baseMapper.deleteByIds(ids) > 0;
    }

    /**
     * 将 OSS 地址转换为浏览器可访问的 URL。
     * 私有桶、以及 MinIO 等未开放匿名读的自建存储，统一走预签名 URL。
     *
     * @param oss OSS对象
     * @return oss 匹配Url的OSS对象
     */
    private SysOssVo matchingUrl(SysOssVo oss) {
        OssClient storage = OssFactory.instance(oss.getService());
        if (shouldUsePresignedUrl(storage)) {
            oss.setUrl(storage.createPresignedGetUrl(oss.getFileName(), Duration.ofSeconds(resolvePresignDurationSeconds())));
        }
        return oss;
    }

    private boolean shouldUsePresignedUrl(OssClient storage) {
        if (AccessPolicyType.PRIVATE == storage.getAccessPolicy()) {
            return true;
        }
        // access_policy=public 但 MinIO 桶默认私有，直链仍 403（头像/附件预览失败）
        return !storage.isCloudService();
    }

    private long resolvePresignDurationSeconds() {
        Long duration = SpringUtils.getProperty(PRESIGN_DURATION_KEY, Long.class, DEFAULT_PRESIGN_DURATION_SECONDS);
        if (duration == null || duration <= 0) {
            return DEFAULT_PRESIGN_DURATION_SECONDS;
        }
        return duration;
    }
}
