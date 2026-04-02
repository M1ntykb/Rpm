package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectFileBo;
import org.dromara.rpm.domain.vo.RpmProjectFileVo;

import java.util.Collection;

/**
 * 项目材料附件
 */
public interface IRpmProjectFileService {

    TableDataInfo<RpmProjectFileVo> queryPageList(RpmProjectFileBo bo, PageQuery pageQuery);

    RpmProjectFileVo queryById(Long fileId);

    Boolean insertByBo(RpmProjectFileBo bo);

    Boolean updateByBo(RpmProjectFileBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);
}
