package org.dromara.rpm.service.impl;

import cn.idev.excel.FastExcel;
import cn.idev.excel.ExcelWriter;
import cn.idev.excel.write.metadata.WriteSheet;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectContract;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmInvoiceRecordMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectContractMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.IRpmProjectReportService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 项目综合报告导出（业务优化 5.7）：基本信息 + 预算执行 + 里程碑 + 成果 + 合同 + 发票 + 状态履历，
 * 多 sheet Excel 一次导出，满足科研汇报与审计检查。
 */
@RequiredArgsConstructor
@Service
public class RpmProjectReportServiceImpl implements IRpmProjectReportService {

    private static final String BUDGET_STATUS_LOCKED = "2";

    private final IRpmProjectService projectService;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectContractMapper contractMapper;
    private final RpmInvoiceRecordMapper invoiceRecordMapper;
    private final RpmProjectStatusLogMapper statusLogMapper;

    @Override
    public void exportComprehensiveReport(Long projectId, HttpServletResponse response) {
        // 归属校验（IDOR 防线）；随后读取忽略数据权限（成员可见项目但未必落在 DP 的负责人/部门列上）
        projectService.ensureProjectAffiliated(projectId);
        RpmProjectVo project = RpmDataPermissionIgnores.ignore(() -> projectMapper.selectVoById(projectId));
        if (project == null) {
            throw new ServiceException("项目不存在");
        }

        RpmProjectBudget lockedBudget = RpmDataPermissionIgnores.ignore(() -> budgetMapper.selectOne(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmProjectBudget>lambdaQuery()
                .eq(RpmProjectBudget::getProjectId, projectId)
                .eq(RpmProjectBudget::getBudgetStatus, BUDGET_STATUS_LOCKED)
                .orderByDesc(RpmProjectBudget::getVersionNo)
                .last("limit 1")));
        // 预算明细挂在 budgetId 下（主键 itemId），执行记录的 budgetItemId 与之对应
        List<RpmProjectBudgetItem> budgetItems = lockedBudget == null ? List.of()
            : RpmDataPermissionIgnores.ignore(() -> budgetItemMapper.selectList(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                    .eq(RpmProjectBudgetItem::getBudgetId, lockedBudget.getBudgetId())
                    .orderByAsc(RpmProjectBudgetItem::getItemId)));
        Map<Long, BigDecimal> executedByItem = sumExecutionByBudgetItem(projectId);
        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .orderByAsc(RpmProjectMilestone::getSortOrder)
                .orderByAsc(RpmProjectMilestone::getPlanDate));
        List<RpmAchievement> achievements = achievementMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmAchievement>lambdaQuery()
                .eq(RpmAchievement::getProjectId, projectId)
                .orderByDesc(RpmAchievement::getPublishDate));
        List<RpmProjectContract> contracts = RpmDataPermissionIgnores.ignore(() -> contractMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmProjectContract>lambdaQuery()
                .eq(RpmProjectContract::getProjectId, projectId)
                .orderByDesc(RpmProjectContract::getSignDate)));
        List<RpmInvoiceRecord> invoices = RpmDataPermissionIgnores.ignore(() -> invoiceRecordMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmInvoiceRecord>lambdaQuery()
                .eq(RpmInvoiceRecord::getProjectId, projectId)
                .orderByDesc(RpmInvoiceRecord::getInvoiceDate)));
        List<RpmProjectStatusLog> statusLogs = RpmDataPermissionIgnores.ignore(() -> statusLogMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, projectId)
                .orderByDesc(RpmProjectStatusLog::getOperateTime)));

        String fileName = URLEncoder.encode(
            "项目综合报告_" + StringUtils.blankToDefault(project.getProjectNo(), String.valueOf(projectId)),
            StandardCharsets.UTF_8).replaceAll("\\+", "%20") + ".xlsx";
        FileUtils.setAttachmentResponseHeader(response, fileName);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=UTF-8");

        try (ExcelWriter writer = FastExcel.write(response.getOutputStream()).build()) {
            writer.write(basicInfoRows(project, lockedBudget), sheetOf(0, "基本信息",
                List.of(List.of("项目"), List.of("内容"))));
            writer.write(budgetRows(budgetItems, executedByItem, lockedBudget), sheetOf(1, "预算执行",
                List.of(List.of("科目编码"), List.of("科目名称"), List.of("预算额(元)"), List.of("已执行(元)"), List.of("执行率(%)"))));
            writer.write(milestoneRows(milestones), sheetOf(2, "里程碑",
                List.of(List.of("里程碑"), List.of("类型"), List.of("计划日期"), List.of("完成日期"), List.of("状态"), List.of("是否逾期"))));
            writer.write(achievementRows(achievements), sheetOf(3, "成果",
                List.of(List.of("类型"), List.of("标题"), List.of("编号"), List.of("级别"), List.of("发布单位"), List.of("发布日期"), List.of("作者/完成人"), List.of("已发布"))));
            writer.write(contractRows(contracts), sheetOf(4, "合同台账",
                List.of(List.of("合同编号"), List.of("合同名称"), List.of("甲方"), List.of("乙方"), List.of("含税金额(元)"), List.of("签订日期"), List.of("合同状态"))));
            writer.write(invoiceRows(invoices), sheetOf(5, "发票台账",
                List.of(List.of("发票号码"), List.of("开票日期"), List.of("价税合计(元)"), List.of("税额(元)"), List.of("购买方"), List.of("销售方"), List.of("科目"))));
            writer.write(statusLogRows(statusLogs), sheetOf(6, "过程履历",
                List.of(List.of("时间"), List.of("操作类型"), List.of("字段"), List.of("变更前"), List.of("变更后"), List.of("原因"), List.of("操作人"))));
        } catch (IOException e) {
            throw new ServiceException("综合报告导出失败");
        }
    }

    private static WriteSheet sheetOf(int index, String name, List<List<String>> head) {
        return FastExcel.writerSheet(index, name).head(head).build();
    }

    private List<List<Object>> basicInfoRows(RpmProjectVo p, RpmProjectBudget lockedBudget) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.of("项目编号", nvl(p.getProjectNo())));
        rows.add(List.of("项目名称", nvl(p.getProjectName())));
        rows.add(List.of("项目类别", nvl(p.getProjectCategory())));
        rows.add(List.of("项目状态", nvl(p.getProjectStatus())));
        rows.add(List.of("申报状态", nvl(p.getApplyStatus())));
        rows.add(List.of("项目负责人", nvl(p.getLeaderNickName())));
        rows.add(List.of("承担部门", nvl(p.getUndertakingDeptName())));
        rows.add(List.of("总预算(万元)", p.getTotalBudgetAmount() == null ? "" : p.getTotalBudgetAmount().toPlainString()));
        rows.add(List.of("锁定预算总额(元)", lockedBudget == null || lockedBudget.getTotalAmount() == null
            ? "" : lockedBudget.getTotalAmount().toPlainString()));
        rows.add(List.of("计划开始", fmtDate(p.getPlanStartDate())));
        rows.add(List.of("计划结束", fmtDate(p.getPlanEndDate())));
        rows.add(List.of("立项通过时间", fmtDateTime(p.getApprovePassTime())));
        rows.add(List.of("归档时间", fmtDateTime(p.getArchiveConfirmTime())));
        return rows;
    }

    private List<List<Object>> budgetRows(List<RpmProjectBudgetItem> items, Map<Long, BigDecimal> executedByItem,
                                          RpmProjectBudget lockedBudget) {
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal totalBudget = BigDecimal.ZERO;
        BigDecimal totalExecuted = BigDecimal.ZERO;
        for (RpmProjectBudgetItem item : items) {
            BigDecimal budget = item.getAmount() == null ? BigDecimal.ZERO : item.getAmount();
            BigDecimal executed = executedByItem.getOrDefault(item.getItemId(), BigDecimal.ZERO);
            totalBudget = totalBudget.add(budget);
            totalExecuted = totalExecuted.add(executed);
            rows.add(List.of(
                nvl(item.getSubjectCode()),
                nvl(item.getSubjectName()),
                budget.toPlainString(),
                executed.toPlainString(),
                ratePercent(executed, budget)));
        }
        rows.add(List.of("合计", lockedBudget != null ? "锁定版本 v" + nvl(String.valueOf(lockedBudget.getVersionNo())) : "",
            totalBudget.toPlainString(), totalExecuted.toPlainString(), ratePercent(totalExecuted, totalBudget)));
        return rows;
    }

    private List<List<Object>> milestoneRows(List<RpmProjectMilestone> list) {
        Date today = new Date();
        List<List<Object>> rows = new ArrayList<>();
        for (RpmProjectMilestone m : list) {
            boolean overdue = m.getPlanDate() != null && m.getPlanDate().before(today) && !"2".equals(m.getMilestoneStatus());
            rows.add(List.of(
                nvl(m.getMilestoneName()),
                nvl(m.getMilestoneType()),
                fmtDate(m.getPlanDate()),
                fmtDate(m.getActualDate()),
                milestoneStatusLabel(m.getMilestoneStatus()),
                overdue ? "是" : "否"));
        }
        return rows;
    }

    private List<List<Object>> achievementRows(List<RpmAchievement> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (RpmAchievement a : list) {
            rows.add(List.of(
                nvl(a.getAchvType()),
                nvl(a.getAchvTitle()),
                nvl(a.getAchvNo()),
                nvl(a.getAchvLevel()),
                nvl(a.getPublishOrg()),
                fmtDate(a.getPublishDate()),
                nvl(a.getAuthors()),
                "1".equals(a.getIsPublished()) ? "是" : "否"));
        }
        return rows;
    }

    private List<List<Object>> contractRows(List<RpmProjectContract> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (RpmProjectContract c : list) {
            rows.add(List.of(
                nvl(c.getContractNo()),
                nvl(c.getContractName()),
                nvl(c.getPartyA()),
                nvl(c.getPartyB()),
                c.getAmountInclTax() == null ? "" : c.getAmountInclTax().toPlainString(),
                fmtDate(c.getSignDate()),
                nvl(c.getContractStatus())));
        }
        return rows;
    }

    private List<List<Object>> invoiceRows(List<RpmInvoiceRecord> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (RpmInvoiceRecord i : list) {
            rows.add(List.of(
                nvl(i.getInvoiceNumber()),
                fmtDate(i.getInvoiceDate()),
                i.getAmountWithTax() == null ? "" : i.getAmountWithTax().toPlainString(),
                i.getTaxAmount() == null ? "" : i.getTaxAmount().toPlainString(),
                nvl(i.getBuyerName()),
                nvl(i.getSellerName()),
                nvl(i.getSubjectName())));
        }
        return rows;
    }

    private List<List<Object>> statusLogRows(List<RpmProjectStatusLog> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (RpmProjectStatusLog l : list) {
            rows.add(List.of(
                fmtDateTime(l.getOperateTime()),
                nvl(l.getChangeType()),
                nvl(l.getFieldCode()),
                nvl(l.getBeforeValue()),
                nvl(l.getAfterValue()),
                nvl(l.getChangeReason()),
                l.getOperatorId() == null ? "" : String.valueOf(l.getOperatorId())));
        }
        return rows;
    }

    private Map<Long, BigDecimal> sumExecutionByBudgetItem(Long projectId) {
        List<RpmBudgetExecution> executions = RpmDataPermissionIgnores.ignore(() -> executionMapper.selectList(
            com.baomidou.mybatisplus.core.toolkit.Wrappers.<RpmBudgetExecution>lambdaQuery()
                .eq(RpmBudgetExecution::getProjectId, projectId)));
        return executions.stream()
            .filter(e -> e.getBudgetItemId() != null && e.getAmount() != null)
            .collect(Collectors.groupingBy(RpmBudgetExecution::getBudgetItemId,
                Collectors.mapping(RpmBudgetExecution::getAmount,
                    Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }

    private static String ratePercent(BigDecimal executed, BigDecimal budget) {
        if (budget == null || budget.signum() <= 0) {
            return "";
        }
        return executed.multiply(BigDecimal.valueOf(100)).divide(budget, 2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String milestoneStatusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "0" -> "未开始";
            case "1" -> "进行中";
            case "2" -> "已完成";
            case "3" -> "延期";
            default -> status == null ? "" : status;
        };
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static String fmtDate(Date d) {
        return d == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(d);
    }

    private static String fmtDateTime(Date d) {
        return d == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(d);
    }
}
