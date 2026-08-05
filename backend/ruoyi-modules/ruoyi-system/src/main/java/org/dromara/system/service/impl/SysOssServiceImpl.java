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
import cn.dev33.satoken.stp.StpUtil;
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
import org.dromara.common.oss.exception.OssException;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.bo.SysOssBo;
import org.dromara.system.domain.vo.SysOssPreviewVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.mapper.SysOssMapper;
import org.dromara.system.service.ISysOssAccessChecker;
import org.dromara.system.service.ISysOssContentPreviewProvider;
import org.dromara.system.service.ISysOssService;
import org.dromara.system.service.OssContentAccessService;
import org.dromara.system.service.support.LibreOfficePdfConverter;
import org.dromara.system.service.support.oss.SecureUploadService;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
     * 可在线预览后缀（不含点，小写）。xls/xlsx/ppt/pptx 仅支持下载。
     */
    private static final Set<String> PREVIEWABLE_SUFFIXES = Set.of(
        "doc", "docx", "txt", "pdf",
        "png", "jpg", "jpeg", "gif", "bmp", "webp", "csv", "md"
    );

    private static final Set<String> NATIVE_IMAGE_SUFFIXES = Set.of(
        "png", "jpg", "jpeg", "gif", "bmp", "webp"
    );

    /** 走 content-text 的后缀（与 RpmOssContentPreviewProvider 文本集对齐的可预览子集） */
    private static final Set<String> TEXT_CONTENT_PREVIEW_SUFFIXES = Set.of("txt", "csv", "md");

    private final SecureUploadService secureUploadService;
    private final SysOssMapper baseMapper;
    private final OssContentAccessService ossContentAccessService;
    private final LibreOfficePdfConverter libreOfficePdfConverter;
    private final ObjectProvider<ISysOssContentPreviewProvider> contentPreviewProvider;
    private final ObjectProvider<ISysOssAccessChecker> ossAccessChecker;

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
                assertReadable(vo);
                try {
                    list.add(this.matchingUrl(vo));
                } catch (ServiceException ex) {
                    throw ex;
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
        assertReadable(sysOss);
        FileUtils.setAttachmentResponseHeader(response, sysOss.getOriginalName());
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE + "; charset=UTF-8");
        OssClient storage = OssFactory.instance(sysOss.getService());
        try {
            storage.download(sysOss.getFileName(), response.getOutputStream(), response::setContentLengthLong);
        } catch (OssException ex) {
            log.warn("oss download failed ossId={} key={} msg={}", ossId, sysOss.getFileName(), ex.getMessage());
            throw new ServiceException("附件不存在或已被删除，请重新上传");
        }
    }

    @Override
    public SysOssPreviewVo preview(Long ossId) {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        assertReadable(sysOss);
        String normalizedSuffix = normalizePreviewSuffix(sysOss.getFileSuffix());
        if (!PREVIEWABLE_SUFFIXES.contains(normalizedSuffix)) {
            throw new ServiceException("该文件类型不支持在线预览");
        }
        // 文件大小校验：纯文本 / .doc HTML 需全量读入；docx 由前端下载，过大同样拒绝预览
        assertPreviewFileSize(sysOss);

        SysOssPreviewVo previewVo = new SysOssPreviewVo();
        previewVo.setOriginalName(sysOss.getOriginalName());
        previewVo.setFileSuffix(sysOss.getFileSuffix());

        if (NATIVE_IMAGE_SUFFIXES.contains(normalizedSuffix)) {
            previewVo.setPreviewMode("native-image");
            previewVo.setNativeUrl(this.matchingUrl(sysOss).getUrl());
            return previewVo;
        }

        ISysOssContentPreviewProvider provider = contentPreviewProvider.getIfAvailable();
        if (provider != null && TEXT_CONTENT_PREVIEW_SUFFIXES.contains(normalizedSuffix)) {
            byte[] textBytes = downloadOssBytes(sysOss);
            if (provider.tryFillPreview(sysOss, normalizedSuffix, textBytes, previewVo)) {
                return previewVo;
            }
        }

        // doc/docx：本机 LibreOffice 可用时优先转 PDF（试验）
        if (("doc".equals(normalizedSuffix) || "docx".equals(normalizedSuffix))
            && libreOfficePdfConverter.isAvailable()) {
            previewVo.setPreviewMode("office-pdf");
            previewVo.setPreviewHint("本机 LibreOffice 转换 PDF 预览");
            return previewVo;
        }

        // docx：前端 docx-preview；后端不下发文件内容
        if ("docx".equals(normalizedSuffix)) {
            previewVo.setPreviewMode("docx-preview");
            return previewVo;
        }

        // 旧版 .doc：POI → content-html
        if ("doc".equals(normalizedSuffix)) {
            if (provider == null) {
                throw new ServiceException("文档预览不可用，请下载后查看");
            }
            byte[] docBytes = downloadOssBytes(sysOss);
            if (provider.tryFillOfficeHtmlPreview(sysOss, normalizedSuffix, docBytes, previewVo)) {
                return previewVo;
            }
            throw new ServiceException("文档预览失败，请下载后查看");
        }

        if ("pdf".equals(normalizedSuffix)) {
            previewVo.setPreviewMode("native-pdf");
            previewVo.setNativeUrl(this.matchingUrl(sysOss).getUrl());
            return previewVo;
        }

        throw new ServiceException("该文件类型不支持在线预览");
    }

    private byte[] downloadOssBytes(SysOssVo sysOss) {
        OssClient storage = OssFactory.instance(sysOss.getService());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        storage.download(sysOss.getFileName(), out, null);
        return out.toByteArray();
    }

    /**
     * 下载/预览/按 ID 列举时的可读性校验，降低任意 ossId IDOR。
     * <ul>
     *   <li>超管或持有 {@code system:oss:list}：放行</li>
     *   <li>上传者本人：放行</li>
     *   <li>业务模块 {@link ISysOssAccessChecker}：按项目等规则放行</li>
     * </ul>
     */
    private void assertReadable(SysOssVo oss) {
        if (oss == null) {
            throw new ServiceException("文件数据不存在!");
        }
        try {
            if (LoginHelper.isSuperAdmin()) {
                return;
            }
            if (StpUtil.hasPermission("system:oss:list")) {
                return;
            }
            Long userId = LoginHelper.getUserId();
            if (userId != null && userId.equals(oss.getCreateBy())) {
                return;
            }
        } catch (Exception ex) {
            // 无登录上下文时（如部分内部调用）不在此放行，继续走业务检查器
            log.debug("oss assertReadable login context unavailable: {}", ex.getMessage());
        }
        ISysOssAccessChecker checker = ossAccessChecker.getIfAvailable();
        if (checker != null && checker.tryAllow(oss)) {
            return;
        }
        throw new ServiceException("无权访问该文件");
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
    public void contentStream(Long ossId, Long exp, String sign, HttpServletResponse response) throws IOException {
        ossContentAccessService.verify(ossId, exp, sign);
        // 签名 URL 无登录态/租户上下文；SysOss 为租户表，需忽略租户线才能按 ossId 命中
        try {
            TenantHelper.ignore(() -> {
                try {
                    streamOssForPreview(ossId, response);
                } catch (IOException e) {
                    throw new ServiceException("预览文件读取失败: " + e.getMessage());
                }
            });
        } catch (ServiceException e) {
            throw e;
        }
    }

    @Override
    public void previewAsPdf(Long ossId, HttpServletResponse response) throws IOException {
        if (!libreOfficePdfConverter.isAvailable()) {
            throw new ServiceException("LibreOffice 预览未启用");
        }
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        assertReadable(sysOss);
        assertPreviewFileSize(sysOss);
        String suffix = normalizePreviewSuffix(sysOss.getFileSuffix());
        if (!"doc".equals(suffix) && !"docx".equals(suffix)) {
            throw new ServiceException("仅支持 doc/docx 转 PDF 预览");
        }

        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("oss-lo-preview-");
            String safeName = "source." + suffix;
            Path source = workDir.resolve(safeName);
            try (OutputStream out = Files.newOutputStream(source)) {
                OssClient storage = OssFactory.instance(sysOss.getService());
                storage.download(sysOss.getFileName(), out, null);
            }
            Path pdf = libreOfficePdfConverter.convertToPdf(source, workDir);
            response.setContentType("application/pdf");
            response.setHeader("Cache-Control", "private, max-age=60");
            String downloadName = resolvePdfPreviewName(sysOss.getOriginalName());
            response.setHeader("Content-Disposition",
                "inline; filename=" + URLEncoder.encode(downloadName, StandardCharsets.UTF_8));
            response.setContentLengthLong(Files.size(pdf));
            try (InputStream in = Files.newInputStream(pdf);
                 OutputStream out = response.getOutputStream()) {
                in.transferTo(out);
            }
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    private static String resolvePdfPreviewName(String originalName) {
        if (StringUtils.isBlank(originalName)) {
            return "preview.pdf";
        }
        int dot = originalName.lastIndexOf('.');
        String base = dot > 0 ? originalName.substring(0, dot) : originalName;
        return base + ".pdf";
    }

    private static void deleteDirectoryQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try {
            if (!Files.exists(dir)) {
                return;
            }
            try (var walk = Files.walk(dir)) {
                walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                        // best-effort cleanup
                    }
                });
            }
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }

    private void streamOssForPreview(Long ossId, HttpServletResponse response) throws IOException {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        String contentType = resolvePreviewContentType(sysOss.getFileSuffix());
        response.setContentType(contentType);
        response.setHeader("Cache-Control", "private, max-age=3600");
        response.setHeader("Content-Disposition", "inline; filename=" + URLEncoder.encode(sysOss.getOriginalName(), StandardCharsets.UTF_8));
        OssClient storage = OssFactory.instance(sysOss.getService());
        storage.download(sysOss.getFileName(), response.getOutputStream(), response::setContentLengthLong);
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
        SecureUploadService.ValidatedUpload validated = secureUploadService.validate(file);
        String suffix = validated.suffix();
        OssClient storage = OssFactory.instance();
        UploadResult uploadResult;
        try {
            uploadResult = storage.uploadSuffix(file.getInputStream(), suffix, file.getSize(), validated.contentType());
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
        SysOssExt ext1 = new SysOssExt();
        ext1.setFileSize(file.getSize());
        ext1.setContentType(validated.contentType());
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
        SecureUploadService.ValidatedUpload validated = secureUploadService.validate(file);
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
            uploadResult = storage.upload(file.getInputStream(), objectKey, file.getSize(), validated.contentType());
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
        SysOssExt ext1 = new SysOssExt();
        ext1.setFileSize(file.getSize());
        ext1.setContentType(validated.contentType());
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
     * 优先走同网关代理（电脑/手机/公网一致）；否则私有桶/MinIO 走预签名。
     *
     * @param oss OSS对象
     * @return oss 匹配Url的OSS对象
     */
    private SysOssVo matchingUrl(SysOssVo oss) {
        if (ossContentAccessService.isBrowserProxyEnabled() && oss.getOssId() != null) {
            oss.setUrl(ossContentAccessService.buildContentUrl(oss.getOssId()));
            return oss;
        }
        oss.setUrl(createPresignedUrl(oss));
        return oss;
    }

    private String createPresignedUrl(SysOssVo oss) {
        OssClient storage = OssFactory.instance(oss.getService());
        if (shouldUsePresignedUrl(storage)) {
            return storage.createPresignedGetUrl(oss.getFileName(), Duration.ofSeconds(resolvePresignDurationSeconds()));
        }
        return oss.getUrl();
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
