package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectContractBo;
import org.dromara.rpm.domain.vo.RpmProjectContractVo;

import java.util.Collection;
import java.util.List;

/**
 * 项目合同服务
 */
public interface IRpmProjectContractService {

    TableDataInfo<RpmProjectContractVo> queryPageList(RpmProjectContractBo bo, PageQuery pageQuery);

    List<RpmProjectContractVo> queryList(RpmProjectContractBo bo);

    RpmProjectContractVo queryById(Long contractId);

    Boolean insertByBo(RpmProjectContractBo bo);

    Boolean updateByBo(RpmProjectContractBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    /** 合同附件识别填单（启发式，后续可按真实模版精调） */
    RpmProjectContractVo parseAttachment(RpmProjectContractBo bo);
}
