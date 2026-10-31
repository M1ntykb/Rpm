package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.bo.RpmProjectFileBo;
import org.dromara.rpm.domain.vo.RpmProjectFileVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectFileService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmProjectFileErrorMessages;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目材料附件
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectFileServiceImpl implements IRpmProjectFileService {

    private final RpmProjectFileMapper fileMapper;
    private final RpmProjectDocTypeMapper docTypeMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectFileVo> queryPageList(RpmProjectFileBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureProjectAffiliated(bo.getProjectId());
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmProjectFile> lqw = Wrappers.<RpmProjectFile>lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectFile::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmProjectFile::getProjectId, scopeIds);
            }
        }
        lqw.orderByDesc(RpmProjectFile::getCreateTime).orderByDesc(RpmProjectFile::getFileId);
        Page<RpmProjectFileVo> page = fileMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        fillDocTypeNames(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectFileVo queryById(Long fileId) {
        RpmProjectFile entity = mustGet(fileId);
        projectService.ensureProjectAffiliated(entity.getProjectId());
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmProjectFileVo vo = projectFileToVo(entity);
        fillProjectInfo(List.of(vo));
        fillDocTypeNames(List.of(vo));
        return vo;
    }

    private void fillProjectInfo(List<RpmProjectFileVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectFileVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectFileVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    @Override
    public Boolean insertByBo(RpmProjectFileBo bo) {
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureProjectFileWritable(bo.getProjectId());
        validDocType(bo.getDocTypeId());
        RpmProjectFile add = projectFileFromBo(bo);
        return fileMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmProjectFileBo bo) {
        RpmProjectFile exist = mustGet(bo.getFileId());
        projectService.ensureProjectWriteAffiliated(exist.getProjectId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureProjectFileWritable(exist.getProjectId());
        validDocType(bo.getDocTypeId());
        RpmProjectFile update = projectFileFromBo(bo);
        update.setProjectId(exist.getProjectId());
        return fileMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmProjectFile> list = fileMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw RpmProjectFileErrorMessages.deletePartialMissing();
            }
            for (RpmProjectFile entity : list) {
                projectService.ensureProjectWriteAffiliated(entity.getProjectId());
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureProjectFileWritable(entity.getProjectId());
            }
        }
        return fileMapper.deleteByIds(ids) > 0;
    }

    private static RpmProjectFile projectFileFromBo(RpmProjectFileBo bo) {
        RpmProjectFile e = new RpmProjectFile();
        e.setFileId(bo.getFileId());
        e.setProjectId(bo.getProjectId());
        e.setDocTypeId(bo.getDocTypeId());
        e.setOssId(bo.getOssId());
        e.setFileName(bo.getFileName());
        e.setRemark(bo.getRemark());
        // 安全：审计字段（createBy/createDept/createTime/updateBy/updateTime）禁止由请求体写入，
        // 交由 MetaObjectHandler 自动填充，防审计记录伪造
        return e;
    }

    private static RpmProjectFileVo projectFileToVo(RpmProjectFile entity) {
        RpmProjectFileVo vo = new RpmProjectFileVo();
        vo.setFileId(entity.getFileId());
        vo.setProjectId(entity.getProjectId());
        vo.setDocTypeId(entity.getDocTypeId());
        vo.setOssId(entity.getOssId());
        vo.setFileName(entity.getFileName());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }

    private RpmProjectFile mustGet(Long fileId) {
        RpmProjectFile entity = fileMapper.selectById(fileId);
        if (entity == null) {
            throw RpmProjectFileErrorMessages.notFound();
        }
        return entity;
    }

    private void validDocType(Long docTypeId) {
        RpmProjectDocType t = docTypeMapper.selectById(docTypeId);
        if (t == null || !"0".equals(t.getStatus())) {
            throw RpmProjectFileErrorMessages.docTypeInvalid();
        }
    }

    private void fillDocTypeNames(List<RpmProjectFileVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<Long> idSet = new HashSet<>();
        for (RpmProjectFileVo vo : rows) {
            if (vo.getDocTypeId() != null) {
                idSet.add(vo.getDocTypeId());
            }
        }
        if (idSet.isEmpty()) {
            return;
        }
        List<RpmProjectDocType> types = docTypeMapper.selectByIds(idSet);
        Map<Long, String> nameById = new HashMap<>();
        for (RpmProjectDocType t : types) {
            nameById.put(t.getDocTypeId(), t.getTypeName());
        }
        for (RpmProjectFileVo vo : rows) {
            if (vo.getDocTypeId() != null) {
                vo.setDocTypeName(nameById.get(vo.getDocTypeId()));
            }
        }
    }
}
