package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveQueryBo;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.domain.vo.RpmHistoricalArchiveDetailVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;

import java.util.Collection;

/**
 * 历史项目归档服务
 */
public interface IRpmHistoricalProjectArchiveService {

    TableDataInfo<RpmProjectVo> queryPageList(RpmHistoricalArchiveQueryBo bo, PageQuery pageQuery);

    RpmHistoricalArchiveDetailVo queryDetail(Long projectId);

    Long createDraft();

    Boolean updateDraft(RpmHistoricalArchiveSaveBo bo);

    Boolean confirmArchive(Long projectId);

    Boolean deleteDraftByIds(Collection<Long> ids);

    Boolean openSupplement(Long projectId);

    Boolean saveSupplement(RpmHistoricalArchiveSaveBo bo);

    Boolean confirmSupplement(Long projectId);
}
