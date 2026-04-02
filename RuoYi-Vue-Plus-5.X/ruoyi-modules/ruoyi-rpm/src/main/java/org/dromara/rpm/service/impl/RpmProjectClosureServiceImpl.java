package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;
import org.dromara.rpm.mapper.RpmProjectClosureMapper;
import org.dromara.rpm.service.IRpmProjectClosureService;
import org.springframework.stereotype.Service;

/**
 * 项目结题归档服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectClosureServiceImpl implements IRpmProjectClosureService {

    private final RpmProjectClosureMapper closureMapper;

    @Override
    public RpmProjectClosureVo queryByProjectId(Long projectId) {
        RpmProjectClosure entity = closureMapper.selectOne(
            Wrappers.<RpmProjectClosure>lambdaQuery()
                .eq(RpmProjectClosure::getProjectId, projectId)
                .orderByDesc(RpmProjectClosure::getArchiveTime)
                .orderByDesc(RpmProjectClosure::getClosureId)
                .last("limit 1"));
        if (entity == null) {
            return new RpmProjectClosureVo();
        }
        return closureMapper.selectVoById(entity.getClosureId());
    }
}
