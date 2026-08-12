package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmNotice;
import org.dromara.rpm.domain.RpmNoticeDept;
import org.dromara.rpm.domain.bo.RpmNoticeBo;
import org.dromara.rpm.domain.vo.RpmNoticeVo;
import org.dromara.rpm.mapper.RpmNoticeDeptMapper;
import org.dromara.rpm.mapper.RpmNoticeMapper;
import org.dromara.rpm.message.RpmMessageDispatchService;
import org.dromara.rpm.service.IRpmNoticeService;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.dromara.rpm.service.support.RpmNoticeAudienceResolver;
import org.dromara.rpm.service.support.RpmNoticeRoleSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RPM 公告
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmNoticeServiceImpl implements IRpmNoticeService {

    private final RpmNoticeMapper noticeMapper;
    private final RpmNoticeDeptMapper noticeDeptMapper;
    private final RpmNoticeAudienceResolver audienceResolver;
    private final IRpmUserMessageService userMessageService;
    private final RpmMessageDispatchService messageDispatchService;

    @Override
    public TableDataInfo<RpmNoticeVo> queryPageList(RpmNoticeBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmNotice> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getTitle()), RpmNotice::getTitle, bo.getTitle());
        lqw.eq(StringUtils.isNotBlank(bo.getNoticeType()), RpmNotice::getNoticeType, bo.getNoticeType());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), RpmNotice::getStatus, bo.getStatus());
        lqw.orderByDesc(RpmNotice::getCreateTime);
        Page<RpmNoticeVo> page = noticeMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmNoticeVo queryById(Long noticeId) {
        RpmNoticeVo vo = noticeMapper.selectVoById(noticeId);
        if (vo == null) {
            return null;
        }
        List<RpmNoticeDept> depts = noticeDeptMapper.selectList(
            Wrappers.<RpmNoticeDept>lambdaQuery().eq(RpmNoticeDept::getNoticeId, noticeId));
        vo.setDeptIds(depts.stream().map(RpmNoticeDept::getDeptId).collect(Collectors.toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmNoticeBo bo) {
        RpmNoticeRoleSupport.assertCanPublishNotice();
        RpmNotice add = MapstructUtils.convert(bo, RpmNotice.class);
        if (add == null) {
            throw new ServiceException("公告参数无效");
        }
        if (StringUtils.isBlank(add.getNoticeType())) {
            add.setNoticeType("NOTICE");
        }
        add.setStatus(RpmMessageBizTypes.NOTICE_STATUS_DRAFT);
        add.setPublishTime(null);
        add.setPublisherUserId(null);
        boolean ok = noticeMapper.insert(add) > 0;
        if (ok) {
            replaceDeptLinks(add.getNoticeId(), bo.getDeptIds());
            bo.setNoticeId(add.getNoticeId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmNoticeBo bo) {
        RpmNoticeRoleSupport.assertCanPublishNotice();
        RpmNotice existing = noticeMapper.selectById(bo.getNoticeId());
        if (existing == null) {
            throw new ServiceException("公告不存在");
        }
        if (RpmMessageBizTypes.NOTICE_STATUS_PUBLISHED.equals(existing.getStatus())) {
            throw new ServiceException("已发布公告请先关闭后再编辑，或新建公告");
        }
        RpmNotice update = MapstructUtils.convert(bo, RpmNotice.class);
        if (update == null) {
            throw new ServiceException("公告参数无效");
        }
        update.setStatus(existing.getStatus());
        update.setPublishTime(existing.getPublishTime());
        update.setPublisherUserId(existing.getPublisherUserId());
        boolean ok = noticeMapper.updateById(update) > 0;
        if (ok) {
            replaceDeptLinks(bo.getNoticeId(), bo.getDeptIds());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        RpmNoticeRoleSupport.assertCanPublishNotice();
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        for (Long id : ids) {
            noticeDeptMapper.delete(Wrappers.<RpmNoticeDept>lambdaQuery().eq(RpmNoticeDept::getNoticeId, id));
        }
        return noticeMapper.deleteByIds(ids) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean publish(Long noticeId) {
        RpmNoticeRoleSupport.assertCanPublishNotice();
        RpmNotice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new ServiceException("公告不存在");
        }
        if (RpmMessageBizTypes.NOTICE_STATUS_PUBLISHED.equals(notice.getStatus())) {
            throw new ServiceException("公告已发布");
        }
        List<RpmNoticeDept> depts = noticeDeptMapper.selectList(
            Wrappers.<RpmNoticeDept>lambdaQuery().eq(RpmNoticeDept::getNoticeId, noticeId));
        if (depts.isEmpty()) {
            throw new ServiceException("请先选择目标组织部门");
        }
        List<Long> selectedDeptIds = depts.stream().map(RpmNoticeDept::getDeptId).toList();
        Set<Long> userIds = audienceResolver.resolveUserIdsForSelectedDepts(selectedDeptIds);

        Date now = new Date();
        notice.setStatus(RpmMessageBizTypes.NOTICE_STATUS_PUBLISHED);
        notice.setPublishTime(now);
        notice.setPublisherUserId(LoginHelper.getUserId());
        boolean ok = noticeMapper.updateById(notice) > 0;
        if (!ok) {
            return false;
        }

        String tenantId = notice.getTenantId() != null ? notice.getTenantId() : TenantHelper.getTenantId();
        String content = notice.getContent() == null ? notice.getTitle() : notice.getContent();
        String link = "/rpm/archive/message?bizType=" + RpmMessageBizTypes.ANNOUNCEMENT + "&bizId=" + noticeId;
        userMessageService.fanoutMessages(
            RpmMessageBizTypes.ANNOUNCEMENT,
            noticeId,
            0,
            notice.getTitle(),
            content,
            link,
            userIds,
            tenantId);

        if (!userIds.isEmpty() && messageDispatchService.isAnnouncementEnabled()) {
            messageDispatchService.dispatchAnnouncement(
                new ArrayList<>(userIds),
                "[" + (notice.getNoticeType() == null ? "公告" : notice.getNoticeType()) + "] " + notice.getTitle());
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean close(Long noticeId) {
        RpmNoticeRoleSupport.assertCanPublishNotice();
        RpmNotice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new ServiceException("公告不存在");
        }
        notice.setStatus(RpmMessageBizTypes.NOTICE_STATUS_CLOSED);
        return noticeMapper.updateById(notice) > 0;
    }

    private void replaceDeptLinks(Long noticeId, List<Long> deptIds) {
        noticeDeptMapper.delete(Wrappers.<RpmNoticeDept>lambdaQuery().eq(RpmNoticeDept::getNoticeId, noticeId));
        if (deptIds == null || deptIds.isEmpty()) {
            return;
        }
        String tenantId = TenantHelper.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            tenantId = "000000";
        }
        for (Long deptId : deptIds) {
            if (deptId == null) {
                continue;
            }
            RpmNoticeDept row = new RpmNoticeDept();
            row.setNoticeId(noticeId);
            row.setDeptId(deptId);
            row.setTenantId(tenantId);
            noticeDeptMapper.insert(row);
        }
    }
}
