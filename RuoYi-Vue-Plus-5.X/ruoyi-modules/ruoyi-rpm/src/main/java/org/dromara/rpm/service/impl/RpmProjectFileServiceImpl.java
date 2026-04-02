package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.bo.RpmProjectFileBo;
import org.dromara.rpm.domain.vo.RpmProjectFileVo;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.service.IRpmProjectFileService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 项目材料附件
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectFileServiceImpl implements IRpmProjectFileService {

    private final RpmProjectFileMapper fileMapper;
    private final RpmProjectDocTypeMapper docTypeMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectFileVo> queryPageList(RpmProjectFileBo bo, PageQuery pageQuery) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmProjectFile> lqw = Wrappers.<RpmProjectFile>lambdaQuery()
            .eq(RpmProjectFile::getProjectId, bo.getProjectId())
            .orderByDesc(RpmProjectFile::getCreateTime)
            .orderByDesc(RpmProjectFile::getFileId);
        Page<RpmProjectFileVo> page = fileMapper.selectVoPage(pageQuery.build(), lqw);
        fillDocTypeNames(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectFileVo queryById(Long fileId) {
        RpmProjectFile entity = mustGet(fileId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmProjectFileVo vo = MapstructUtils.convert(entity, RpmProjectFileVo.class);
        fillDocTypeNames(List.of(vo));
        return vo;
    }

    @Override
    public Boolean insertByBo(RpmProjectFileBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureProjectFileWritable(bo.getProjectId());
        validDocType(bo.getDocTypeId());
        RpmProjectFile add = MapstructUtils.convert(bo, RpmProjectFile.class);
        return fileMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmProjectFileBo bo) {
        RpmProjectFile exist = mustGet(bo.getFileId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureProjectFileWritable(exist.getProjectId());
        validDocType(bo.getDocTypeId());
        RpmProjectFile update = MapstructUtils.convert(bo, RpmProjectFile.class);
        update.setProjectId(exist.getProjectId());
        return fileMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmProjectFile> list = fileMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw new ServiceException("附件不存在或已删除");
            }
            for (RpmProjectFile entity : list) {
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureProjectFileWritable(entity.getProjectId());
            }
        }
        return fileMapper.deleteByIds(ids) > 0;
    }

    private RpmProjectFile mustGet(Long fileId) {
        RpmProjectFile entity = fileMapper.selectById(fileId);
        if (entity == null) {
            throw new ServiceException("附件不存在");
        }
        return entity;
    }

    private void validDocType(Long docTypeId) {
        RpmProjectDocType t = docTypeMapper.selectById(docTypeId);
        if (t == null || !"0".equals(t.getStatus())) {
            throw new ServiceException("材料类型无效或已停用");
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
