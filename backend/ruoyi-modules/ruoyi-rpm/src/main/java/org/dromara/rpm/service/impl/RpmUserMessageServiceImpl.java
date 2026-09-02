package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmUserMessage;
import org.dromara.rpm.domain.bo.RpmUserMessageBo;
import org.dromara.rpm.domain.vo.RpmUserMessageVo;
import org.dromara.rpm.mapper.RpmUserMessageMapper;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.dromara.rpm.service.IRpmUserNotifyPreferenceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 统一站内信收件箱
 */
@Slf4j
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmUserMessageServiceImpl implements IRpmUserMessageService {

    /** 同日同业务同单据合并的提醒类 bizType（公告等内容实体不合并） */
    private static final Set<String> AGGREGATABLE_BIZ_TYPES = Set.of(
        RpmMessageBizTypes.MILESTONE_REMIND,
        RpmMessageBizTypes.PERIOD_REMIND,
        RpmMessageBizTypes.BUDGET_WARN,
        RpmMessageBizTypes.APPROVAL_URGE);

    private final RpmUserMessageMapper messageMapper;
    private final IRpmUserNotifyPreferenceService preferenceService;

    @Override
    public TableDataInfo<RpmUserMessageVo> queryMyPage(RpmUserMessageBo bo, PageQuery pageQuery) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<RpmUserMessage> lqw = Wrappers.lambdaQuery();
        lqw.eq(RpmUserMessage::getUserId, userId);
        lqw.eq(StringUtils.isNotBlank(bo.getBizType()), RpmUserMessage::getBizType, bo.getBizType());
        lqw.eq(StringUtils.isNotBlank(bo.getReadFlag()), RpmUserMessage::getReadFlag, bo.getReadFlag());
        lqw.orderByDesc(RpmUserMessage::getCreateTime);
        Page<RpmUserMessage> page = messageMapper.selectPage(pageQuery.build(), lqw);
        Page<RpmUserMessageVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVos(page.getRecords()));
        return TableDataInfo.build(voPage);
    }

    @Override
    public long countMyUnread() {
        Long userId = LoginHelper.getUserId();
        return messageMapper.selectCount(
            Wrappers.<RpmUserMessage>lambdaQuery()
                .eq(RpmUserMessage::getUserId, userId)
                .eq(RpmUserMessage::getReadFlag, RpmMessageBizTypes.READ_NO));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean markRead(Long messageId) {
        Long userId = LoginHelper.getUserId();
        Date now = new Date();
        return messageMapper.update(null, new LambdaUpdateWrapper<RpmUserMessage>()
            .set(RpmUserMessage::getReadFlag, RpmMessageBizTypes.READ_YES)
            .set(RpmUserMessage::getReadTime, now)
            .set(RpmUserMessage::getUpdateTime, now)
            .eq(RpmUserMessage::getMessageId, messageId)
            .eq(RpmUserMessage::getUserId, userId)
            .eq(RpmUserMessage::getReadFlag, RpmMessageBizTypes.READ_NO)) > 0
            || messageMapper.selectCount(Wrappers.<RpmUserMessage>lambdaQuery()
            .eq(RpmUserMessage::getMessageId, messageId)
            .eq(RpmUserMessage::getUserId, userId)) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean markAllRead() {
        Long userId = LoginHelper.getUserId();
        Date now = new Date();
        messageMapper.update(null, new LambdaUpdateWrapper<RpmUserMessage>()
            .set(RpmUserMessage::getReadFlag, RpmMessageBizTypes.READ_YES)
            .set(RpmUserMessage::getReadTime, now)
            .set(RpmUserMessage::getUpdateTime, now)
            .eq(RpmUserMessage::getUserId, userId)
            .eq(RpmUserMessage::getReadFlag, RpmMessageBizTypes.READ_NO));
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void fanoutMessages(String bizType, Long bizId, int remindSeq, String title, String content,
                               String linkUrl, Collection<Long> userIds, String tenantId) {
        if (userIds == null || userIds.isEmpty() || bizId == null || StringUtils.isBlank(bizType)) {
            return;
        }
        // 用户通知偏好过滤（无设置记录 = 开启；业务优化 5.6）
        Set<Long> enabledUserIds = preferenceService.filterEnabled(bizType, userIds);
        if (enabledUserIds.isEmpty()) {
            return;
        }
        String tid = StringUtils.isBlank(tenantId) ? "000000" : tenantId;
        Date now = new Date();
        String safeTitle = title == null ? "" : title;
        String safeContent = content == null ? "" : (content.length() > 1900 ? content.substring(0, 1900) : content);
        // 同日同类同单据合并（防刷屏）：当天已有同 bizType+bizId 消息时更新为最新内容并重置未读
        boolean aggregatable = AGGREGATABLE_BIZ_TYPES.contains(bizType);
        Date dayStart = aggregatable
            ? Date.from(LocalDate.now(ZoneId.systemDefault()).atStartOfDay(ZoneId.systemDefault()).toInstant())
            : null;
        for (Long userId : enabledUserIds) {
            if (userId == null) {
                continue;
            }
            if (aggregatable && mergeIntoTodayMessage(userId, bizType, bizId, safeTitle, safeContent, linkUrl, dayStart, now)) {
                continue;
            }
            RpmUserMessage msg = new RpmUserMessage();
            msg.setTenantId(tid);
            msg.setUserId(userId);
            msg.setBizType(bizType);
            msg.setBizId(bizId);
            msg.setRemindSeq(remindSeq);
            msg.setTitle(safeTitle);
            msg.setContent(safeContent);
            msg.setLinkUrl(linkUrl);
            msg.setReadFlag(RpmMessageBizTypes.READ_NO);
            msg.setCreateTime(now);
            msg.setUpdateTime(now);
            try {
                messageMapper.insert(msg);
            } catch (DuplicateKeyException ex) {
                log.debug("[rpm-msg] skip duplicate inbox userId={} bizType={} bizId={} seq={}",
                    userId, bizType, bizId, remindSeq);
            }
        }
    }

    /** 同日同 bizType+bizId 已存在消息时，原地更新为最新内容并重新标记未读；返回是否命中合并。 */
    private boolean mergeIntoTodayMessage(Long userId, String bizType, Long bizId, String title, String content,
                                          String linkUrl, Date dayStart, Date now) {
        RpmUserMessage existing = messageMapper.selectOne(Wrappers.<RpmUserMessage>lambdaQuery()
            .eq(RpmUserMessage::getUserId, userId)
            .eq(RpmUserMessage::getBizType, bizType)
            .eq(RpmUserMessage::getBizId, bizId)
            .ge(RpmUserMessage::getCreateTime, dayStart)
            .orderByDesc(RpmUserMessage::getCreateTime)
            .last("limit 1"));
        if (existing == null) {
            return false;
        }
        existing.setTitle(title);
        existing.setContent(content);
        existing.setLinkUrl(linkUrl);
        existing.setReadFlag(RpmMessageBizTypes.READ_NO);
        existing.setReadTime(null);
        existing.setUpdateTime(now);
        messageMapper.updateById(existing);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean clearMyMessages() {
        Long userId = LoginHelper.getUserId();
        messageMapper.delete(Wrappers.<RpmUserMessage>lambdaQuery()
            .eq(RpmUserMessage::getUserId, userId));
        return true;
    }

    @Override
    public List<RpmUserMessageVo> toVos(List<?> entities) {
        List<RpmUserMessageVo> list = new ArrayList<>();
        if (entities == null) {
            return list;
        }
        for (Object o : entities) {
            if (!(o instanceof RpmUserMessage m)) {
                continue;
            }
            RpmUserMessageVo vo = new RpmUserMessageVo();
            vo.setMessageId(m.getMessageId());
            vo.setBizType(m.getBizType());
            vo.setBizId(m.getBizId());
            vo.setRemindSeq(m.getRemindSeq());
            vo.setTitle(m.getTitle());
            vo.setContent(m.getContent());
            vo.setLinkUrl(m.getLinkUrl());
            vo.setReadFlag(m.getReadFlag());
            vo.setReadTime(m.getReadTime());
            vo.setCreateTime(m.getCreateTime());
            list.add(vo);
        }
        return list;
    }
}
