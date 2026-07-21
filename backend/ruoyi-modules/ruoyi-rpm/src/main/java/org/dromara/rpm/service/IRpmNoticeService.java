package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmNoticeBo;
import org.dromara.rpm.domain.vo.RpmNoticeVo;

import java.util.Collection;

/**
 * RPM 公告
 */
public interface IRpmNoticeService {

    TableDataInfo<RpmNoticeVo> queryPageList(RpmNoticeBo bo, PageQuery pageQuery);

    RpmNoticeVo queryById(Long noticeId);

    Boolean insertByBo(RpmNoticeBo bo);

    Boolean updateByBo(RpmNoticeBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids);

    Boolean publish(Long noticeId);

    Boolean close(Long noticeId);
}
