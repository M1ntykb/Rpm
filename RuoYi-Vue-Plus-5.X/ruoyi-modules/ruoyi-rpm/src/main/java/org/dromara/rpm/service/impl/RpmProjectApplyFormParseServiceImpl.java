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

import org.dromara.rpm.service.support.applyform.RpmApplyFormParseException;

import org.dromara.common.json.utils.JsonUtils;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.vo.SysOssVo;

import org.dromara.system.service.ISysOssService;

import org.springframework.stereotype.Service;



import java.io.ByteArrayInputStream;

import java.io.ByteArrayOutputStream;

import java.util.List;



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

    /**
     * 申报表解析文件大小上限（50MB）：OCR 全量读入内存 + PDF 渲染，大文件易 OOM。
     */
    private static final long PARSE_MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;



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

        assertParseFileSize(oss);

        byte[] bytes = downloadOssBytes(oss);

        String filename = StringUtils.blankToDefault(oss.getOriginalName(), "attachment." + oss.getFileSuffix());

        IApplyFormParser parser = resolveParser(filename, bytes);

        if (parser == null) {

            throw RpmApplyFormParseException.unsupportedFormat(filename);

        }

        RpmApplyFormParseVo vo;

        try (ByteArrayInputStream in = new ByteArrayInputStream(bytes)) {

            boolean enableOcr = isPdfFilename(filename) || applyFormOcrProperties.isOcrEnabled();
            vo = parser.parse(in, ParseOptions.defaults()
                .setEnableOcr(enableOcr)
                .setMaxMembersHint(applyFormOcrProperties.getMaxMembersHint())
                .setParseBudgetTable(true));

        } catch (RpmApplyFormParseException ex) {

            log.warn("applyForm parse failed projectId={} ossId={} code={} notes={}",

                projectId, bo.getOssId(), ex.getCode(), ex.getParseNotes());

            String userMsg = StringUtils.isNotBlank(ex.getParseNotes()) ? ex.getParseNotes() : ex.getMessage();
            ServiceException se = new ServiceException(userMsg, ex.getCode());
            se.setDetailMessage(ex.getParseNotes());
            throw se;

        } catch (Exception ex) {

            log.warn("applyForm parse unexpected projectId={} ossId={}", projectId, bo.getOssId(), ex);

            throw new ServiceException("申报表解析失败：" + ex.getMessage());

        }

        log.info("applyForm parse success projectId={} ossId={} parser={} members={}",

            projectId, bo.getOssId(), parser.getClass().getSimpleName(),

            vo.getMemberList() == null ? 0 : vo.getMemberList().size());

        vo.setOssId(bo.getOssId());

        vo.setOriginalFileName(oss.getOriginalName());

        if (StringUtils.isNotBlank(project.getApplyAttachmentOssIds())) {

            String ids = "," + project.getApplyAttachmentOssIds() + ",";

            if (!ids.contains("," + bo.getOssId() + ",")) {

                vo.getParseNotes().add("提示：所选附件未登记在本项目申报附件中，识别结果仅供参考");

            }

        }

        return vo;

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

    /**
     * 申报表解析文件大小校验：与 {@code SysOssServiceImpl#PREVIEW_MAX_FILE_SIZE_BYTES} 对齐 50MB，
     * 超过则拒绝解析（OCR 全量读入内存 + PDF 渲染，大文件易 OOM），引导用户拆分或手工录入。
     */
    private void assertParseFileSize(SysOssVo oss) {
        String ext1 = oss.getExt1();
        if (StringUtils.isBlank(ext1)) {
            return;
        }
        try {
            SysOssExt ext = JsonUtils.parseObject(ext1, SysOssExt.class);
            if (ext == null || ext.getFileSize() == null) {
                return;
            }
            if (ext.getFileSize() > PARSE_MAX_FILE_SIZE_BYTES) {
                throw new ServiceException("申报表文件过大(>50MB)，请拆分 PDF 或改用手工录入");
            }
        } catch (ServiceException se) {
            throw se;
        } catch (Exception ex) {
            log.warn("applyForm parse file size check skipped, parse ext1 failed ossId={} msg={}",
                oss.getOssId(), ex.getMessage());
        }
    }

}


