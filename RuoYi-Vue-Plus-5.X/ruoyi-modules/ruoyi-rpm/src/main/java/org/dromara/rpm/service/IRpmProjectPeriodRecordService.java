package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;

import java.util.Collection;

/**
 * 项目月度/阶段填报
 */
public interface IRpmProjectPeriodRecordService {

    TableDataInfo<RpmProjectPeriodRecordVo> queryPageList(RpmProjectPeriodRecordBo bo, PageQuery pageQuery);

    RpmProjectPeriodRecordVo queryById(Long recordId);

    Boolean insertByBo(RpmProjectPeriodRecordBo bo);

    Boolean updateByBo(RpmProjectPeriodRecordBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);
}
