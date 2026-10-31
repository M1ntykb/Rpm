package org.dromara.rpm.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.bo.RpmProjectStartupConfirmBo;
import org.dromara.rpm.domain.vo.RpmProjectStartupPlanVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 复用项目里程碑承接启动确认，未确认的建议不落库。 */
@Service
@DS("slave")
@RequiredArgsConstructor
public class RpmProjectStartupService {
    private static final String MARKER = "STARTUP:";
    private final RpmProjectMapper projectMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final IRpmProjectService projectService;
    private final IRpmProjectMilestoneService milestoneService;

    public RpmProjectStartupPlanVo preview(Long projectId) {
        projectService.ensureProjectAffiliated(projectId);
        projectService.ensureInProgress(projectId);
        RpmProject project = requireProject(projectMapper.selectById(projectId));
        LocalDate start = localDate(project.getPlanStartDate());
        LocalDate end = localDate(project.getPlanEndDate());
        List<RpmProjectMilestone> existing = existing(projectId);
        RpmProjectStartupPlanVo plan = new RpmProjectStartupPlanVo();
        plan.setProjectId(projectId);
        plan.setPlanStartDate(project.getPlanStartDate());
        plan.setPlanEndDate(project.getPlanEndDate());
        long days = ChronoUnit.DAYS.between(start, end);
        List<RpmProjectStartupPlanVo.Item> rows = new ArrayList<>();
        rows.add(suggestion("OPENING", "开题确认", "确认实施方案、执行分工及经费预算", start.plusDays(Math.min(30, days / 4)), existing));
        rows.add(suggestion("MID_TERM", "中期检查", "核对阶段目标、成果与经费，准备中期报告", start.plusDays(days / 2), existing));
        rows.add(suggestion("FINAL_CLOSURE", "结题验收", "准备验收材料、成果清单与经费说明", end, existing));
        plan.setMilestones(rows);
        return plan;
    }

    @Transactional(rollbackFor = Exception.class)
    public int confirm(RpmProjectStartupConfirmBo bo) {
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureInProgress(bo.getProjectId());
        // 同项目确认串行化，同时覆盖重复点击和并发请求。
        RpmProject project = requireProject(projectMapper.selectByIdForUpdate(bo.getProjectId()));
        if (!"IN_PROGRESS".equals(project.getProjectStatus())) throw new ServiceException("仅在研项目可以确认启动节点");
        List<RpmProjectMilestone> existing = existing(bo.getProjectId());
        Set<String> seen = new HashSet<>();
        int created = 0;
        for (RpmProjectStartupConfirmBo.Item item : bo.getMilestones()) {
            String type = milestoneType(item.getTaskKey());
            if (!seen.add(item.getTaskKey())) throw new ServiceException("启动节点类型重复");
            LocalDate date = localDate(item.getPlanDate());
            if (date.isBefore(localDate(project.getPlanStartDate())) || date.isAfter(localDate(project.getPlanEndDate()))) {
                throw new ServiceException("启动节点日期须在项目计划周期内");
            }
            if (contains(existing, item.getTaskKey())) continue;
            RpmProjectMilestoneBo row = new RpmProjectMilestoneBo();
            row.setProjectId(bo.getProjectId());
            row.setMilestoneName(item.getMilestoneName().trim());
            row.setMilestoneDesc(item.getMilestoneDesc());
            row.setMilestoneType(type);
            row.setPlanDate(item.getPlanDate());
            row.setMilestoneStatus("0");
            row.setRemindDaysBefore("7,3,1");
            row.setSortOrder(created);
            row.setRemark(MARKER + item.getTaskKey());
            if (!milestoneService.insertByBo(row)) throw new ServiceException("启动节点创建失败");
            created++;
        }
        return created;
    }

    private List<RpmProjectMilestone> existing(Long projectId) {
        return milestoneMapper.selectList(Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, projectId));
    }

    private static RpmProjectStartupPlanVo.Item suggestion(String key, String name, String desc, LocalDate date,
                                                          List<RpmProjectMilestone> existing) {
        RpmProjectStartupPlanVo.Item item = new RpmProjectStartupPlanVo.Item();
        item.setTaskKey(key);
        item.setMilestoneName(name);
        item.setMilestoneDesc(desc);
        item.setPlanDate(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        item.setExisting(contains(existing, key));
        return item;
    }

    private static boolean contains(List<RpmProjectMilestone> rows, String key) {
        return rows.stream().anyMatch(row -> (MARKER + key).equals(row.getRemark())
            || (!"OPENING".equals(key) && milestoneType(key).equals(row.getMilestoneType()))
            || ("OPENING".equals(key) && row.getMilestoneName() != null && row.getMilestoneName().contains("开题")));
    }

    private static String milestoneType(String key) {
        if (key == null) throw new ServiceException("启动任务类型不能为空");
        return switch (key) {
            case "OPENING" -> "OTHER";
            case "MID_TERM" -> "MID_TERM";
            case "FINAL_CLOSURE" -> "FINAL_CLOSURE";
            default -> throw new ServiceException("不支持的启动任务类型");
        };
    }

    private static RpmProject requireProject(RpmProject project) {
        if (project == null) throw new ServiceException("项目不存在");
        if (project.getPlanStartDate() == null || project.getPlanEndDate() == null
            || localDate(project.getPlanStartDate()).isAfter(localDate(project.getPlanEndDate()))) {
            throw new ServiceException("请先完善项目计划开始和结束日期");
        }
        return project;
    }

    private static LocalDate localDate(Date date) {
        if (date == null) throw new ServiceException("计划日期不能为空");
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
