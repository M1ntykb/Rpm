package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmUserMessageBo;
import org.dromara.rpm.domain.vo.RpmUserMessageVo;

import java.util.Collection;
import java.util.List;

/**
 * 统一站内信收件箱
 */
public interface IRpmUserMessageService {

    TableDataInfo<RpmUserMessageVo> queryMyPage(RpmUserMessageBo bo, PageQuery pageQuery);

    long countMyUnread();

    Boolean markRead(Long messageId);

    Boolean markAllRead();

    /** 清空我的站内信（物理删除当前用户消息） */
    Boolean clearMyMessages();

    /**
     * 批量写入收件箱（幂等：唯一键冲突则跳过）。
     */
    void fanoutMessages(String bizType, Long bizId, int remindSeq, String title, String content,
                        String linkUrl, Collection<Long> userIds, String tenantId);

    List<RpmUserMessageVo> toVos(List<?> entities);
}
