package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.enums.OssStorageZone;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmOssUploadService;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.dromara.rpm.service.support.oss.RpmOssCategoryResolver;
import org.dromara.rpm.service.support.oss.RpmOssPathBuilder;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * RPM 业务附件 OSS 上传实现。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmOssUploadServiceImpl implements IRpmOssUploadService {

    private final RpmProjectMapper projectMapper;
    private final RpmOssCategoryResolver categoryResolver;
    private final ISysOssService ossService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysOssVo upload(MultipartFile file, Long projectId, String category, Long docTypeId, String zone) {
        if (projectId == null) {
            throw RpmOssUploadErrorMessages.projectRequired();
        }
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmOssUploadErrorMessages.projectNotFound();
        }

        OssStorageZone storageZone = OssStorageZone.fromParam(zone);
        if (storageZone == null) {
            throw RpmOssUploadErrorMessages.zoneInvalid();
        }

        RpmOssCategory cat = categoryResolver.resolve(category, docTypeId);
        String ym;
        String dir;
        if (storageZone == OssStorageZone.RPM_ARCHIVE) {
            ym = project.getOssArchiveYm();
            dir = project.getOssArchiveDir();
            if (StringUtils.isBlank(ym) || StringUtils.isBlank(dir)) {
                if (StringUtils.isBlank(ym)) {
                    ym = RpmOssPathBuilder.resolveArchiveYm(
                        project.getArchiveConfirmTime(),
                        project.getFormalApplyTime(),
                        project.getApplyFillDate(),
                        project.getCreateTime());
                }
                if (StringUtils.isBlank(dir)) {
                    dir = RpmOssPathBuilder.buildProjectDir(project.getProjectId(), project.getProjectName());
                }
                RpmProject patch = new RpmProject();
                patch.setProjectId(project.getProjectId());
                patch.setOssArchiveYm(ym);
                patch.setOssArchiveDir(dir);
                patch.setVersion(project.getVersion());
                projectMapper.updateById(patch);
            }
        } else {
            ym = project.getOssStorageYm();
            dir = project.getOssStorageDir();
            if (StringUtils.isBlank(ym) || StringUtils.isBlank(dir)) {
                if (StringUtils.isBlank(ym)) {
                    ym = RpmOssPathBuilder.resolveYm(
                        project.getFormalApplyTime(), project.getApplyFillDate(), project.getCreateTime());
                }
                if (StringUtils.isBlank(dir)) {
                    dir = RpmOssPathBuilder.buildProjectDir(project.getProjectId(), project.getProjectName());
                }
                RpmProject patch = new RpmProject();
                patch.setProjectId(project.getProjectId());
                patch.setOssStorageYm(ym);
                patch.setOssStorageDir(dir);
                patch.setVersion(project.getVersion());
                projectMapper.updateById(patch);
            }
        }

        OssClient storage = OssFactory.instance();
        String key = RpmOssPathBuilder.buildObjectKey(
            storage.getPrefix(), ym, dir, cat, file.getOriginalFilename(), storage::exists, storageZone);
        return ossService.upload(file, key);
    }
}
