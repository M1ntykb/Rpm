package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.vo.RpmInvoiceRecordVo;

/**
 * 发票识别 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmInvoiceRecordMapper extends BaseMapperPlus<RpmInvoiceRecord, RpmInvoiceRecordVo> {

    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    }, joinStr = "AND")
    default RpmInvoiceRecord selectByIdForUpdate(Long invoiceId) {
        return selectOne(Wrappers.<RpmInvoiceRecord>lambdaQuery()
            .eq(RpmInvoiceRecord::getInvoiceId, invoiceId)
            .last(" FOR UPDATE"));
    }
}
