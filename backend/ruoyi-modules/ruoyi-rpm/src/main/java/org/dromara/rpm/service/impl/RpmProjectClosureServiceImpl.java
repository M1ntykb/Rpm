package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;
import org.dromara.rpm.mapper.RpmProjectClosureMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectClosureService;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 项目结题归档服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectClosureServiceImpl implements IRpmProjectClosureService {

    private final RpmProjectClosureMapper closureMapper;
    private final RpmProjectMapper projectMapper;

    @Override
    public RpmProjectClosureVo queryByProjectId(Long projectId) {
        RpmProjectClosure entity = closureMapper.selectOne(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectClosure::getProjectId)
                .eq(RpmProjectClosure::getProjectId, projectId)
                .orderByDesc(RpmProjectClosure::getArchiveTime)
                .orderByDesc(RpmProjectClosure::getClosureId)
                .last("limit 1"));
        if (entity == null) {
            return new RpmProjectClosureVo();
        }
        return closureMapper.selectVoById(entity.getClosureId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertByProjectId(Long projectId, RpmHistoricalArchiveSaveBo bo) {
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectClosure existing = closureMapper.selectOne(
            Wrappers.<RpmProjectClosure>lambdaQuery()
                .eq(RpmProjectClosure::getProjectId, projectId)
                .orderByDesc(RpmProjectClosure::getClosureId)
                .last("limit 1"));

        RpmProjectClosure entity = existing != null ? existing : new RpmProjectClosure();
        entity.setProjectId(projectId);
        RpmProjectDataScopeSync.fromProject(project, entity);
        if (bo != null) {
            if (StringUtils.isNotBlank(bo.getClosureSummary())) {
                entity.setClosureSummary(bo.getClosureSummary());
            }
            if (StringUtils.isNotBlank(bo.getAcceptanceResult())) {
                entity.setAcceptanceResult(bo.getAcceptanceResult());
            }
            if (bo.getAcceptanceDate() != null) {
                entity.setAcceptanceDate(bo.getAcceptanceDate());
            }
            if (StringUtils.isNotBlank(bo.getArchiveBoxNo())) {
                entity.setArchiveBoxNo(bo.getArchiveBoxNo());
            }
            if (StringUtils.isNotBlank(bo.getArchiveLocation())) {
                entity.setArchiveLocation(bo.getArchiveLocation());
            }
            if (bo.getReportOssId() != null) {
                entity.setReportOssId(bo.getReportOssId());
            }
            if (StringUtils.isNotBlank(bo.getDigitalArchivePath())) {
                entity.setDigitalArchivePath(bo.getDigitalArchivePath());
            }
            if (StringUtils.isNotBlank(bo.getClosureRemark())) {
                entity.setRemark(bo.getClosureRemark());
            }
        }
        if (entity.getArchiveTime() == null) {
            entity.setArchiveTime(new Date());
        }
        if (entity.getArchiveUserId() == null && LoginHelper.isLogin()) {
            entity.setArchiveUserId(LoginHelper.getUserId());
        }
        if (existing == null) {
            closureMapper.insert(entity);
        } else {
            closureMapper.updateById(entity);
        }
    }
}
