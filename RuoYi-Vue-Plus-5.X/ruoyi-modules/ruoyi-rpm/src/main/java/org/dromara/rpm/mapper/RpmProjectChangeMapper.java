package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;

/**
 * 项目字段变更申请 Mapper
 */
@DS("slave")
public interface RpmProjectChangeMapper extends BaseMapperPlus<RpmProjectChange, RpmProjectChangeVo> {

    /**
     * 同一事务内对变更申请主键行加锁，用于手工审批、流程办结等读-改-写路径。
     */
    default RpmProjectChange selectByIdForUpdate(Long changeId) {
        return selectOne(Wrappers.<RpmProjectChange>lambdaQuery()
            .eq(RpmProjectChange::getChangeId, changeId)
            .last(" FOR UPDATE"));
    }
}

