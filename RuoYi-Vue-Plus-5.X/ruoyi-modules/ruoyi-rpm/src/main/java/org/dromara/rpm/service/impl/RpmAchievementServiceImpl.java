package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.service.IRpmAchievementService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 项目成果服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmAchievementServiceImpl implements IRpmAchievementService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
        "PAPER", "PATENT", "SOFTWARE_COPYRIGHT", "BOOK", "AWARD", "STANDARD", "OTHER");

    private final RpmAchievementMapper achievementMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmAchievement> lqw = buildQueryWrapper(bo);
        Page<RpmAchievementVo> page = achievementMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmAchievementVo queryById(Long achievementId) {
        RpmAchievement entity = mustGet(achievementId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        return MapstructUtils.convert(entity, RpmAchievementVo.class);
    }

    @Override
    public RpmAchievementStatsVo queryStatsByProjectId(Long projectId) {
        projectService.ensureInProgressOrCompleted(projectId);
        RpmAchievementStatsVo vo = new RpmAchievementStatsVo();
        vo.setProjectId(projectId);
        long total = achievementMapper.selectCount(Wrappers.<RpmAchievement>lambdaQuery()
            .eq(RpmAchievement::getProjectId, projectId));
        vo.setTotalCount(total);
        QueryWrapper<RpmAchievement> qw = Wrappers.query();
        qw.select("achv_type", "count(1) as cnt");
        qw.eq("project_id", projectId);
        qw.groupBy("achv_type");
        List<Map<String, Object>> maps = achievementMapper.selectMaps(qw);
        List<RpmAchievementStatsVo.TypeCount> list = new ArrayList<>();
        for (Map<String, Object> m : maps) {
            RpmAchievementStatsVo.TypeCount tc = new RpmAchievementStatsVo.TypeCount();
            Object type = m.get("achv_type");
            Object cnt = m.get("cnt");
            tc.setAchvType(type == null ? null : type.toString());
            tc.setCount(cnt == null ? 0L : Long.parseLong(cnt.toString()));
            list.add(tc);
        }
        vo.setByType(list);
        return vo;
    }

    @Override
    public List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo) {
        if (bo == null || bo.getProjectId() == null) {
            throw new ServiceException("项目ID不能为空");
        }
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmAchievement> lqw = buildQueryWrapper(bo);
        List<RpmAchievement> achievements = achievementMapper.selectList(lqw);
        RpmAchievementStatsVo stats = buildStatsByList(bo.getProjectId(), achievements);
        List<RpmAchievementCollectionExportVo> rows = new ArrayList<>();
        RpmAchievementCollectionExportVo totalRow = new RpmAchievementCollectionExportVo();
        totalRow.setProjectId(stats.getProjectId());
        totalRow.setAchvType("合计");
        totalRow.setCount(stats.getTotalCount() == null ? 0L : stats.getTotalCount());
        rows.add(totalRow);
        for (RpmAchievementStatsVo.TypeCount tc : stats.getByType()) {
            RpmAchievementCollectionExportVo row = new RpmAchievementCollectionExportVo();
            row.setProjectId(stats.getProjectId());
            row.setAchvType(tc.getAchvType());
            row.setCount(tc.getCount());
            rows.add(row);
        }
        return rows;
    }

    private static RpmAchievementStatsVo buildStatsByList(Long projectId, List<RpmAchievement> achievements) {
        RpmAchievementStatsVo stats = new RpmAchievementStatsVo();
        stats.setProjectId(projectId);
        stats.setTotalCount((long) achievements.size());
        java.util.Map<String, Long> countByType = new java.util.LinkedHashMap<>();
        for (RpmAchievement achievement : achievements) {
            String key = StringUtils.blankToDefault(achievement.getAchvType(), "UNKNOWN");
            countByType.merge(key, 1L, Long::sum);
        }
        List<RpmAchievementStatsVo.TypeCount> byType = new ArrayList<>(countByType.size());
        for (java.util.Map.Entry<String, Long> entry : countByType.entrySet()) {
            RpmAchievementStatsVo.TypeCount tc = new RpmAchievementStatsVo.TypeCount();
            tc.setAchvType(entry.getKey());
            tc.setCount(entry.getValue());
            byType.add(tc);
        }
        stats.setByType(byType);
        return stats;
    }

    @Override
    public Boolean insertByBo(RpmAchievementBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmAchievement add = MapstructUtils.convert(bo, RpmAchievement.class);
        validBeforeSave(add);
        return achievementMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmAchievementBo bo) {
        RpmAchievement exist = mustGet(bo.getAchievementId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmAchievement update = MapstructUtils.convert(bo, RpmAchievement.class);
        update.setProjectId(exist.getProjectId());
        validBeforeSave(update);
        return achievementMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmAchievement> list = achievementMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw new ServiceException("成果记录不存在或已删除");
            }
            for (RpmAchievement entity : list) {
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return achievementMapper.deleteByIds(ids) > 0;
    }

    private LambdaQueryWrapper<RpmAchievement> buildQueryWrapper(RpmAchievementBo bo) {
        LambdaQueryWrapper<RpmAchievement> lqw = Wrappers.lambdaQuery();
        lqw.eq(RpmAchievement::getProjectId, bo.getProjectId());
        lqw.eq(StringUtils.isNotBlank(bo.getAchvType()), RpmAchievement::getAchvType, bo.getAchvType());
        lqw.like(StringUtils.isNotBlank(bo.getAchvTitle()), RpmAchievement::getAchvTitle, bo.getAchvTitle());
        lqw.orderByDesc(RpmAchievement::getPublishDate)
            .orderByDesc(RpmAchievement::getAchievementId);
        return lqw;
    }

    private RpmAchievement mustGet(Long achievementId) {
        RpmAchievement entity = achievementMapper.selectById(achievementId);
        if (entity == null) {
            throw new ServiceException("成果记录不存在");
        }
        return entity;
    }

    private void validBeforeSave(RpmAchievement entity) {
        if (StringUtils.isBlank(entity.getAchvType())) {
            throw new ServiceException("成果类型不能为空");
        }
        String type = entity.getAchvType().toUpperCase();
        if (!ALLOWED_TYPES.contains(type)) {
            throw new ServiceException("成果类型无效，请使用字典：PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER");
        }
        entity.setAchvType(type);
        if (entity.getPublishDate() != null && entity.getPublishDate().after(new Date())) {
            throw new ServiceException("成果日期不能晚于当前日期");
        }
    }
}
