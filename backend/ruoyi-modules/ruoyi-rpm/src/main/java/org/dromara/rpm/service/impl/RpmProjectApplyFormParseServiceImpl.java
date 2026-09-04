package org.dromara.rpm.service.impl;



import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.dromara.common.core.exception.ServiceException;

import org.dromara.common.core.utils.StringUtils;

import org.dromara.common.oss.core.OssClient;

import org.dromara.common.oss.factory.OssFactory;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.RpmProject;

import org.dromara.rpm.domain.bo.RpmApplyFormParseBo;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import org.dromara.rpm.mapper.RpmProjectMapper;

import org.dromara.rpm.service.IRpmProjectApplyFormParseService;

import org.dromara.rpm.service.IRpmProjectService;

import org.dromara.rpm.service.support.RpmApprovalErrorMessages;

import org.dromara.rpm.service.support.applyform.IApplyFormParser;

import org.dromara.rpm.service.support.applyform.ParseOptions;

import org.dromara.rpm.service.support.applyform.ParseProgressCallback;

import org.dromara.rpm.service.support.applyform.RpmApplyFormDelegatingOcrTextExtractor;
import org.dromara.rpm.service.support.applyform.RpmApplyFormOcrResultCache;
import org.dromara.rpm.service.support.applyform.RpmApplyFormParseException;

import org.dromara.rpm.service.support.applyform.RpmApplyFormParseGuards;

import org.dromara.system.domain.vo.SysOssVo;

import org.dromara.system.service.ISysOssService;

import org.springframework.stereotype.Service;



import cn.hutool.crypto.SecureUtil;

import java.io.ByteArrayInputStream;

import java.io.ByteArrayOutputStream;

import java.util.List;

import java.util.concurrent.Semaphore;

import java.util.concurrent.TimeUnit;



/**

 * 申报表 doc/docx/pdf 识别实现（可插拔 Parser 路由）。

 */

@Slf4j

@RequiredArgsConstructor

@Service

public class RpmProjectApplyFormParseServiceImpl implements IRpmProjectApplyFormParseService {



    private static final String APPLY_DRAFT = "0";



    private final RpmProjectMapper projectMapper;

    private final IRpmProjectService projectService;

    private final ISysOssService ossService;

    private final List<IApplyFormParser> applyFormParsers;

    private final RpmApplyFormOcrProperties applyFormOcrProperties;

    private final RpmApplyFormOcrResultCache resultCache;

    private final RpmApplyFormDelegatingOcrTextExtractor ocrRouter;

    /**
     * 同步 OCR 并发限流（D 兜底）：扫描 PDF 单次 7-10min、Tesseract native + BufferedImage 占内存，
     * 多并发易 OOM。许可数 2 与异步线程池核心线程对齐；获取超时 30s 避免接口在网关侧先 504。
     * <p>异步化（A 方案）上线后，同步入口仅作 fallback，限流仍保留以防灰度切换瞬时流量。
     */
    private static final Semaphore OCR_SYNC_SEMAPHORE = new Semaphore(2);

    /**
     * 同步 OCR 限流获取许可的最大等待时长（秒）；超时抛「OCR 繁忙」引导用户稍后重试。
     */
    private static final long OCR_SYNC_ACQUIRE_TIMEOUT_SECONDS = 30L;



    @Override

    public RpmApplyFormParseVo parseFromOss(Long projectId, RpmApplyFormParseBo bo) {

        RpmProject project = projectMapper.selectById(projectId);

        if (project == null) {

            throw RpmApprovalErrorMessages.projectNotFound();

        }

        projectService.ensureApplyFormParseAllowed(projectId);

        SysOssVo oss = ossService.getById(bo.getOssId());

        if (oss == null) {

            throw new ServiceException("附件不存在或已删除");

        }

        RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, bo.getOssId());
        RpmApplyFormParseGuards.assertParseFileSize(oss);

        boolean acquired = false;

        try {

            acquired = OCR_SYNC_SEMAPHORE.tryAcquire(OCR_SYNC_ACQUIRE_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (!acquired) {

                throw new ServiceException("OCR 繁忙，请稍后重试");

            }

            return doParse(project, oss, downloadOssBytes(oss), null, true);

        } catch (ServiceException se) {

            throw se;

        } catch (InterruptedException ie) {

            Thread.currentThread().interrupt();

            throw new ServiceException("OCR 解析被中断，请稍后重试");

        } catch (Exception ex) {

            log.warn("applyForm parse unexpected projectId={} ossId={} msg={}", projectId, bo.getOssId(), ex.getMessage());

            throw new ServiceException("申报表解析失败，请检查文件后重试");

        } finally {

            if (acquired) {

                OCR_SYNC_SEMAPHORE.release();

            }

        }

    }



    /**

     * 同步与异步共用的核心解析逻辑。

     * <p>异步执行器传入 {@code callback} 用于阶段进度回写；同步入口传 {@code null}（无进度回写）。

     *

     * @param project  已加载的项目实体（同步入口在权限校验后传入；异步执行器在租户上下文内加载）

     * @param oss      已加载的 OSS 附件 VO

     * @param callback 进度回调，null 表示同步调用无需进度

     * @return 解析结果 VO

     */

    RpmApplyFormParseVo doParse(RpmProject project, SysOssVo oss, byte[] bytes, ParseProgressCallback callback) {
        return doParse(project, oss, bytes, callback, false);
    }

    RpmApplyFormParseVo doParse(
        RpmProject project, SysOssVo oss, byte[] bytes, ParseProgressCallback callback, boolean useSyncCache) {

        Long projectId = project.getProjectId();
        Long ossId = oss.getOssId();
        String engineId = ocrRouter.resolveActiveEngineId();

        if (useSyncCache && resultCache.isCacheEnabled()) {
            String md5 = SecureUtil.md5().digestHex(bytes);
            RpmApplyFormParseVo cached = resultCache.get(ossId, md5, engineId);
            if (cached != null) {
                log.info("applyForm parse sync cache HIT projectId={} ossId={} md5={}", projectId, ossId, md5);
                cached.setOssId(ossId);
                cached.setOriginalFileName(oss.getOriginalName());
                return cached;
            }
        }

        RpmApplyFormParseVo vo = doParseInternal(project, oss, bytes, callback);
        if (useSyncCache && resultCache.isCacheEnabled() && vo != null) {
            String md5 = SecureUtil.md5().digestHex(bytes);
            resultCache.put(ossId, md5, engineId, vo);
        }
        return vo;
    }

    private RpmApplyFormParseVo doParseInternal(
        RpmProject project, SysOssVo oss, byte[] bytes, ParseProgressCallback callback) {

        Long projectId = project.getProjectId();
        Long ossId = oss.getOssId();

        if (callback != null) {

            callback.update("DOWNLOAD", 5);

        }

        String filename = StringUtils.blankToDefault(oss.getOriginalName(), "attachment." + oss.getFileSuffix());

        IApplyFormParser parser = resolveParser(filename, bytes);

        if (parser == null) {

            throw RpmApplyFormParseException.unsupportedFormat(filename);

        }

        if (callback != null) {

            callback.update("EXTRACT_TEXT", 15);

        }

        RpmApplyFormParseVo vo;

        try (ByteArrayInputStream in = new ByteArrayInputStream(bytes)) {

            boolean enableOcr = isPdfFilename(filename) || applyFormOcrProperties.isOcrEnabled();
            vo = parser.parse(in, ParseOptions.defaults()
                .setEnableOcr(enableOcr)
                .setMaxMembersHint(applyFormOcrProperties.getMaxMembersHint())
                .setParseBudgetTable(true)
                .setMaxPages(applyFormOcrProperties.getOcrTesseract().getMaxPages())
                .setProgressCallback(callback));

        } catch (RpmApplyFormParseException ex) {

            log.warn("applyForm parse failed projectId={} ossId={} code={} notes={}",

                projectId, ossId, ex.getCode(), ex.getParseNotes());

            String userMsg = StringUtils.isNotBlank(ex.getParseNotes())
                ? ex.getParseNotes()
                : "申报表解析失败，请检查文件后重试";
            ServiceException se = new ServiceException(userMsg, ex.getCode());
            se.setDetailMessage(ex.getParseNotes());
            throw se;

        } catch (Exception ex) {

            log.warn("applyForm parse unexpected projectId={} ossId={}", projectId, ossId, ex);

            throw new ServiceException("申报表解析失败，请检查文件后重试");

        }

        log.info("applyForm parse success projectId={} ossId={} parser={} members={}",

            projectId, ossId, parser.getClass().getSimpleName(),

            vo.getMemberList() == null ? 0 : vo.getMemberList().size());

        vo.setOssId(ossId);

        vo.setOriginalFileName(oss.getOriginalName());

        if (callback != null) {

            callback.update("DONE", 100);

        }

        return vo;

    }



    @Override

    public RpmApplyFormParseVo doParseForAsync(Long projectId, Long ossId, ParseProgressCallback callback) {

        RpmProject project = projectMapper.selectById(projectId);

        if (project == null) {

            throw RpmApprovalErrorMessages.projectNotFound();

        }

        SysOssVo oss = ossService.getById(ossId);

        if (oss == null) {

            throw new ServiceException("附件不存在或已删除");

        }

        RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, ossId);
        RpmApplyFormParseGuards.assertParseFileSize(oss);

        byte[] bytes = downloadOssBytes(oss);

        return doParse(project, oss, bytes, callback, false);

    }

    @Override
    public byte[] downloadOssBytesForAsync(Long ossId) {
        SysOssVo oss = ossService.getById(ossId);
        if (oss == null) {
            throw new ServiceException("附件不存在或已删除");
        }
        return downloadOssBytes(oss);
    }

    @Override
    public RpmApplyFormParseVo doParseWithBytes(Long projectId, Long ossId, byte[] bytes, ParseProgressCallback callback) {
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        SysOssVo oss = ossService.getById(ossId);
        if (oss == null) {
            throw new ServiceException("附件不存在或已删除");
        }
        return doParse(project, oss, bytes, callback, false);
    }



    private static boolean isPdfFilename(String filename) {
        if (StringUtils.isBlank(filename)) {
            return false;
        }
        String lower = filename.trim().toLowerCase();
        return lower.endsWith(".pdf");
    }

    private IApplyFormParser resolveParser(String filename, byte[] bytes) {

        try (ByteArrayInputStream peek = new ByteArrayInputStream(bytes)) {

            for (IApplyFormParser parser : applyFormParsers) {

                if (parser.supports(filename, peek)) {

                    return parser;

                }
            }
        } catch (Exception ex) {

            log.debug("applyForm parser resolve failed filename={}", filename, ex);

        }
        return null;
    }



    private byte[] downloadOssBytes(SysOssVo oss) {

        OssClient storage = OssFactory.instance(oss.getService());

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        storage.download(oss.getFileName(), out, null);

        return out.toByteArray();

    }

}


