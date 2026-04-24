package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;

/**
 * 项目状态变更申请 Mapper
 */
@DS("slave")
public interface RpmProjectStatusRequestMapper extends BaseMapperPlus<RpmProjectStatusRequest, RpmProjectStatusRequestVo> {

    /**
     * 同一事务内对申请主键行加锁，用于手工审批、流程回写等读-改-写路径。
     */
    default RpmProjectStatusRequest selectByIdForUpdate(Long requestId) {
        return selectOne(Wrappers.<RpmProjectStatusRequest>lambdaQuery()
            .eq(RpmProjectStatusRequest::getRequestId, requestId)
            .last(" FOR UPDATE"));
    }
}
