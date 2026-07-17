package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectChangeApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectChangeBo;
import org.dromara.rpm.domain.bo.RpmProjectCollectionSubmitBo;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;

/**
 * 项目字段变更申请
 */
public interface IRpmProjectChangeService {

    TableDataInfo<RpmProjectChangeVo> queryPageList(RpmProjectChangeBo bo, PageQuery pageQuery);

    RpmProjectChangeVo queryById(Long changeId);

    Boolean submitByBo(RpmProjectChangeBo bo);

    Boolean approveByBo(RpmProjectChangeApproveBo bo);

    Boolean submitCollectionByBo(RpmProjectCollectionSubmitBo bo);
}

