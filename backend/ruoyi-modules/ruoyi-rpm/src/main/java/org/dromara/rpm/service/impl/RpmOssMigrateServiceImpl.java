package org.dromara.rpm.service.impl;

import cn.hutool.core.convert.Convert;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.oss.core.OssClient;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.vo.RpmOssMigrateItemVo;
import org.dromara.rpm.domain.vo.RpmOssMigrateReportVo;
import org.dromara.rpm.domain.vo.RpmOssMigrateStatus;
import org.dromara.rpm.enums.OssStorageZone;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectClosureMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmOssMigrateService;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.dromara.rpm.service.support.oss.RpmOssCategoryResolver;
import org.dromara.rpm.service.support.oss.RpmOssPathBuilder;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.enums.UserOssCategory;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysOssService;
import org.dromara.system.service.ISysUserService;
import org.dromara.system.service.support.oss.SysUserOssPathBuilder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * RPM 业务附件与用户头像 OSS 存量迁移实现。
 */
@Slf4j
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmOssMigrateServiceImpl implements IRpmOssMigrateService {

    private static final int DETAIL_CAP = 500;
    private static final String ENTRY_SOURCE_HISTORICAL = "HISTORICAL";

    private final RpmProjectFileMapper projectFileMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectClosureMapper closureMapper;
    private final RpmProjectAcceptanceMapper acceptanceMapper;
    private final RpmProjectStatusRequestMapper statusRequestMapper;
    private final RpmOssCategoryResolver categoryResolver;
    private final ISysOssService ossService;
    private final SysUserMapper userMapper;
    private final ISysUserService userService;

    @Override
    public RpmOssMigrateReportVo migrate(boolean dryRun) {
        LinkedHashMap<Long, MigrateCandidate> candidates = new LinkedHashMap<>();
        collectRpmCandidates(candidates);
        SpringUtils.getAopProxy(this).collectUserAvatarCandidates(candidates);

        List<RpmOssMigrateItemVo> allItems = new ArrayList<>(candidates.size());
        Map<Long, RpmProject> projectCache = new HashMap<>();

        for (MigrateCandidate candidate : candidates.values()) {
            allItems.add(migrateOne(candidate, dryRun, projectCache));
        }

        RpmOssMigrateReportVo report = buildReport(allItems);
        log.info("OSS migrate finished dryRun={} total={} success={} skip={} fail={} wouldMigrate={}",
            dryRun, allItems.size(), report.getSuccess(), report.getSkip(), report.getFail(), report.getWouldMigrate());
        return report;
    }

    private void collectRpmCandidates(Map<Long, MigrateCandidate> candidates) {
        List<RpmProjectFile> files = projectFileMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectFile::getProjectId).isNotNull(RpmProjectFile::getOssId));
        for (RpmProjectFile file : files) {
            putProjectCandidate(candidates, file.getOssId(), file.getProjectId(), file.getDocTypeId(), null);
        }

        List<RpmProject> projects = projectMapper.selectList(
            Wrappers.lambdaQuery(RpmProject.class).isNotNull(RpmProject::getApplyAttachmentOssIds));
        for (RpmProject project : projects) {
            addProjectOssIds(candidates, project.getApplyAttachmentOssIds(), project.getProjectId(), RpmOssCategory.APPLY_FORM);
        }

        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectMilestone::getProjectId).isNotNull(RpmProjectMilestone::getAttachmentOssIds));
        for (RpmProjectMilestone milestone : milestones) {
            addProjectOssIds(candidates, milestone.getAttachmentOssIds(), milestone.getProjectId(), RpmOssCategory.MILESTONE);
        }

        List<RpmProjectClosure> closures = closureMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectClosure::getProjectId).isNotNull(RpmProjectClosure::getReportOssId));
        for (RpmProjectClosure closure : closures) {
            putProjectCandidate(candidates, closure.getReportOssId(), closure.getProjectId(), null, RpmOssCategory.CLOSURE);
        }

        List<RpmProjectAcceptance> acceptances = acceptanceMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectAcceptance::getProjectId).isNotNull(RpmProjectAcceptance::getAttachmentOssIds));
        for (RpmProjectAcceptance acceptance : acceptances) {
            addProjectOssIds(candidates, acceptance.getAttachmentOssIds(), acceptance.getProjectId(), RpmOssCategory.CLOSURE);
        }

        List<RpmProjectStatusRequest> statusRequests = statusRequestMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectStatusRequest::getProjectId).isNotNull(RpmProjectStatusRequest::getAttachmentOssIds));
        for (RpmProjectStatusRequest request : statusRequests) {
            addProjectOssIds(candidates, request.getAttachmentOssIds(), request.getProjectId(), RpmOssCategory.OTHER);
        }
    }

    @DS("master")
    protected void collectUserAvatarCandidates(Map<Long, MigrateCandidate> candidates) {
        List<SysUser> users = userMapper.selectList(
            Wrappers.lambdaQuery(SysUser.class).isNotNull(SysUser::getAvatar));
        for (SysUser user : users) {
            if (user.getAvatar() == null) {
                continue;
            }
            candidates.putIfAbsent(user.getAvatar(), MigrateCandidate.user(user.getAvatar(), user.getUserId(), user.getTenantId()));
        }
    }

    private void addProjectOssIds(Map<Long, MigrateCandidate> candidates, String ossIdsStr, Long projectId,
                                  RpmOssCategory category) {
        if (StringUtils.isBlank(ossIdsStr) || projectId == null) {
            return;
        }
        for (Long ossId : StringUtils.splitTo(ossIdsStr, Convert::toLong)) {
            if (ossId == null) {
                continue;
            }
            putProjectCandidate(candidates, ossId, projectId, null, category);
        }
    }

    private void putProjectCandidate(Map<Long, MigrateCandidate> candidates, Long ossId, Long projectId,
                                     Long docTypeId, RpmOssCategory fixedCategory) {
        if (ossId == null || projectId == null) {
            return;
        }
        candidates.putIfAbsent(ossId, MigrateCandidate.project(ossId, projectId, docTypeId, fixedCategory));
    }

    private RpmOssMigrateItemVo migrateOne(MigrateCandidate candidate, boolean dryRun,
                                           Map<Long, RpmProject> projectCache) {
        RpmOssMigrateItemVo item = new RpmOssMigrateItemVo();
        item.setOssId(candidate.ossId);
        try {
            // sys_oss 在 master；本类默认 @DS("slave")，必须切主库查询
            SysOssVo sysOss = SpringUtils.getAopProxy(this).getOssOnMaster(candidate.ossId);
            if (sysOss == null) {
                item.setStatus(RpmOssMigrateStatus.FAIL);
                item.setMessage("sys_oss 记录不存在");
                return item;
            }

            String oldKey = sysOss.getFileName();
            item.setOldKey(oldKey);
            OssClient storage = OssFactory.instance(sysOss.getService());
            String prefix = storage.getPrefix();

            if (alreadyInZone(oldKey, prefix)) {
                item.setStatus(RpmOssMigrateStatus.SKIP);
                item.setMessage("已在目标分区");
                return item;
            }

            String newKey = candidate.userAvatar
                ? SpringUtils.getAopProxy(this).buildUserObjectKeyOnMaster(candidate, sysOss, storage, dryRun)
                : buildProjectObjectKey(candidate, sysOss, storage, projectCache, dryRun);
            item.setNewKey(newKey);

            if (dryRun) {
                item.setStatus(RpmOssMigrateStatus.WOULD_MIGRATE);
                return item;
            }

            storage.copy(oldKey, newKey);
            if (!storage.exists(newKey)) {
                item.setStatus(RpmOssMigrateStatus.FAIL);
                item.setMessage("复制后目标对象不存在");
                return item;
            }

            Long oldLen = safeContentLength(storage, oldKey);
            Long newLen = safeContentLength(storage, newKey);
            if (oldLen != null && newLen != null && !Objects.equals(oldLen, newLen)) {
                item.setStatus(RpmOssMigrateStatus.FAIL);
                item.setMessage("复制后大小不一致: old=" + oldLen + " new=" + newLen);
                return item;
            }

            String url = storage.getUrl() + "/" + newKey;
            SpringUtils.getAopProxy(this).updateOssOnMaster(candidate.ossId, newKey, url);
            storage.delete(oldKey);

            item.setStatus(RpmOssMigrateStatus.SUCCESS);
            return item;
        } catch (Exception ex) {
            log.error("OSS migrate failed ossId={} dryRun={}", candidate.ossId, dryRun, ex);
            item.setStatus(RpmOssMigrateStatus.FAIL);
            item.setMessage(ex.getMessage());
            return item;
        }
    }

    @DS("master")
    protected SysOssVo getOssOnMaster(Long ossId) {
        return ossService.getById(ossId);
    }

    @DS("master")
    protected void updateOssOnMaster(Long ossId, String objectKey, String url) {
        ossService.updateObjectKey(ossId, objectKey, url);
    }

    private String buildProjectObjectKey(MigrateCandidate candidate, SysOssVo sysOss, OssClient storage,
                                         Map<Long, RpmProject> projectCache, boolean dryRun) {
        RpmProject project = projectCache.computeIfAbsent(candidate.projectId, projectMapper::selectById);
        if (project == null) {
            throw new IllegalStateException("项目不存在: " + candidate.projectId);
        }

        OssStorageZone zone = resolveZone(project);
        String ym;
        String dir;
        if (zone == OssStorageZone.RPM_ARCHIVE) {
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
                if (!dryRun) {
                    patchProjectArchivePaths(project, ym, dir);
                }
                project.setOssArchiveYm(ym);
                project.setOssArchiveDir(dir);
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
                if (!dryRun) {
                    patchProjectStoragePaths(project, ym, dir);
                }
                project.setOssStorageYm(ym);
                project.setOssStorageDir(dir);
            }
        }

        RpmOssCategory category = candidate.fixedCategory != null
            ? candidate.fixedCategory
            : categoryResolver.resolve(null, candidate.docTypeId);
        String fileName = StringUtils.isNotBlank(sysOss.getOriginalName())
            ? sysOss.getOriginalName()
            : oldKeyFileName(sysOss.getFileName());
        // dry-run 不访问 MinIO，避免环境 endpoint 误配导致预演失败
        Predicate<String> keyExists = dryRun ? key -> false : storage::exists;
        return RpmOssPathBuilder.buildObjectKey(
            storage.getPrefix(), ym, dir, category, fileName, keyExists, zone);
    }

    @DS("master")
    protected String buildUserObjectKeyOnMaster(MigrateCandidate candidate, SysOssVo sysOss,
                                                OssClient storage, boolean dryRun) {
        return buildUserObjectKey(candidate, sysOss, storage, dryRun);
    }

    private String buildUserObjectKey(MigrateCandidate candidate, SysOssVo sysOss, OssClient storage,
                                      boolean dryRun) {
        SysUser user = userMapper.selectById(candidate.userId);
        if (user == null) {
            throw new IllegalStateException("用户不存在: " + candidate.userId);
        }
        String ym = user.getOssStorageYm();
        if (StringUtils.isBlank(ym)) {
            ym = SysUserOssPathBuilder.resolveYm(new Date());
            if (!dryRun) {
                userService.updateUserOssStorageYm(candidate.userId, ym);
            }
        }
        String tenantId = StringUtils.isNotBlank(candidate.tenantId) ? candidate.tenantId : user.getTenantId();
        String fileName = StringUtils.isNotBlank(sysOss.getOriginalName()) ? sysOss.getOriginalName() : oldKeyFileName(sysOss.getFileName());
        Predicate<String> keyExists = dryRun ? key -> false : storage::exists;
        return SysUserOssPathBuilder.buildObjectKey(
            storage.getPrefix(), tenantId, ym, candidate.userId, UserOssCategory.AVATAR, fileName, keyExists);
    }

    private void patchProjectStoragePaths(RpmProject project, String ym, String dir) {
        RpmProject patch = new RpmProject();
        patch.setProjectId(project.getProjectId());
        patch.setOssStorageYm(ym);
        patch.setOssStorageDir(dir);
        patch.setVersion(project.getVersion());
        projectMapper.updateById(patch);
    }

    private void patchProjectArchivePaths(RpmProject project, String ym, String dir) {
        RpmProject patch = new RpmProject();
        patch.setProjectId(project.getProjectId());
        patch.setOssArchiveYm(ym);
        patch.setOssArchiveDir(dir);
        patch.setVersion(project.getVersion());
        projectMapper.updateById(patch);
    }

    private OssStorageZone resolveZone(RpmProject project) {
        if (ENTRY_SOURCE_HISTORICAL.equals(project.getEntrySource()) || project.getArchiveConfirmTime() != null) {
            return OssStorageZone.RPM_ARCHIVE;
        }
        return OssStorageZone.RPM;
    }

    static boolean alreadyInZone(String fileName, String prefix) {
        if (StringUtils.isBlank(fileName)) {
            return false;
        }
        String key = stripOptionalPrefix(fileName, prefix);
        return key.startsWith("rpm/") || key.startsWith("rpm-archive/") || key.startsWith("users/");
    }

    private static String stripOptionalPrefix(String key, String prefix) {
        if (StringUtils.isBlank(prefix)) {
            return key;
        }
        String normalizedPrefix = prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
        if (key.startsWith(normalizedPrefix + "/")) {
            return key.substring(normalizedPrefix.length() + 1);
        }
        if (key.startsWith(normalizedPrefix)) {
            String remainder = key.substring(normalizedPrefix.length());
            return remainder.startsWith("/") ? remainder.substring(1) : remainder;
        }
        return key;
    }

    private static String oldKeyFileName(String oldKey) {
        if (StringUtils.isBlank(oldKey)) {
            return oldKey;
        }
        int slash = oldKey.lastIndexOf('/');
        return slash >= 0 ? oldKey.substring(slash + 1) : oldKey;
    }

    private static Long safeContentLength(OssClient storage, String key) {
        try {
            return storage.contentLength(key);
        } catch (Exception ex) {
            return null;
        }
    }

    private RpmOssMigrateReportVo buildReport(List<RpmOssMigrateItemVo> allItems) {
        RpmOssMigrateReportVo report = new RpmOssMigrateReportVo();
        for (RpmOssMigrateItemVo item : allItems) {
            switch (item.getStatus()) {
                case SUCCESS -> report.setSuccess(report.getSuccess() + 1);
                case SKIP -> report.setSkip(report.getSkip() + 1);
                case FAIL -> report.setFail(report.getFail() + 1);
                case WOULD_MIGRATE -> report.setWouldMigrate(report.getWouldMigrate() + 1);
                default -> throw new IllegalStateException("未知迁移状态: " + item.getStatus());
            }
        }

        List<RpmOssMigrateItemVo> details = new ArrayList<>();
        for (RpmOssMigrateItemVo item : allItems) {
            if (item.getStatus() == RpmOssMigrateStatus.FAIL) {
                details.add(item);
            }
        }
        for (RpmOssMigrateItemVo item : allItems) {
            if (item.getStatus() != RpmOssMigrateStatus.FAIL && details.size() < DETAIL_CAP) {
                details.add(item);
            }
        }
        report.setItems(details);
        return report;
    }

    private static final class MigrateCandidate {

        private final Long ossId;
        private final boolean userAvatar;
        private final Long projectId;
        private final Long docTypeId;
        private final RpmOssCategory fixedCategory;
        private final Long userId;
        private final String tenantId;

        private MigrateCandidate(Long ossId, boolean userAvatar, Long projectId, Long docTypeId,
                                 RpmOssCategory fixedCategory, Long userId, String tenantId) {
            this.ossId = ossId;
            this.userAvatar = userAvatar;
            this.projectId = projectId;
            this.docTypeId = docTypeId;
            this.fixedCategory = fixedCategory;
            this.userId = userId;
            this.tenantId = tenantId;
        }

        static MigrateCandidate project(Long ossId, Long projectId, Long docTypeId, RpmOssCategory fixedCategory) {
            return new MigrateCandidate(ossId, false, projectId, docTypeId, fixedCategory, null, null);
        }

        static MigrateCandidate user(Long ossId, Long userId, String tenantId) {
            return new MigrateCandidate(ossId, true, null, null, null, userId, tenantId);
        }
    }
}
