package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.vo.RpmProjectDocTypeVo;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.service.IRpmProjectDocTypeService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 项目材料类型
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectDocTypeServiceImpl implements IRpmProjectDocTypeService {

    private final RpmProjectDocTypeMapper docTypeMapper;

    @Override
    public List<RpmProjectDocTypeVo> listEnabledTypes() {
        List<RpmProjectDocType> list = docTypeMapper.selectList(
            Wrappers.<RpmProjectDocType>lambdaQuery()
                .eq(RpmProjectDocType::getStatus, "0")
                .orderByAsc(RpmProjectDocType::getSortOrder)
                .orderByAsc(RpmProjectDocType::getDocTypeId));
        return list.stream().map(RpmProjectDocTypeServiceImpl::docTypeToVo).toList();
    }

    private static RpmProjectDocTypeVo docTypeToVo(RpmProjectDocType t) {
        RpmProjectDocTypeVo vo = new RpmProjectDocTypeVo();
        vo.setDocTypeId(t.getDocTypeId());
        vo.setTypeCode(t.getTypeCode());
        vo.setTypeName(t.getTypeName());
        vo.setBizPhase(t.getBizPhase());
        vo.setSortOrder(t.getSortOrder());
        vo.setStatus(t.getStatus());
        return vo;
    }
}
