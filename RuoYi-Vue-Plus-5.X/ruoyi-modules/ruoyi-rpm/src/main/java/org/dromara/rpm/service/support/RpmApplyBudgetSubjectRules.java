package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmProjectBudgetItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 《科研项目费用预算表》科目结构：与申报阶段 {@code RpmProjectApplyBudgetServiceImpl} 口径一致。
 */
public final class RpmApplyBudgetSubjectRules {

    private RpmApplyBudgetSubjectRules() {
    }

    private static final Map<String, List<String>> EXPENSE_PARENT_TO_CHILDREN;

    static {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("D01", List.of("D02", "D03", "D04", "D01_OTHER"));
        m.put("D05", List.of("D06", "D07", "D08", "D09", "D05_OTHER"));
        m.put("D10", List.of("D11", "D12", "D10_OTHER"));
        m.put("D13", List.of("D14", "D15", "D13_OTHER"));
        m.put("D16", List.of("D17", "D18", "D19", "D16_OTHER"));
        m.put("D21", List.of("D22", "D23", "D24", "D21_OTHER"));
        m.put("D25", List.of("D26", "D27", "D28", "D29", "D25_OTHER"));
        EXPENSE_PARENT_TO_CHILDREN = Collections.unmodifiableMap(m);
    }

    public static final Set<String> EXPENSE_PARENT_SUBJECT_CODES = Collections.unmodifiableSet(EXPENSE_PARENT_TO_CHILDREN.keySet());

    /** 申报表模板全部科目编码（含大类与专项拨款） */
    public static final Set<String> TEMPLATE_SUBJECT_CODES;

    static {
        Set<String> all = new LinkedHashSet<>();
        all.addAll(EXPENSE_PARENT_TO_CHILDREN.keySet());
        for (List<String> children : EXPENSE_PARENT_TO_CHILDREN.values()) {
            all.addAll(children);
        }
        all.add("D20");
        all.add("D20_OTHER");
        all.add("D30");
        all.add("D30_OTHER");
        all.add("D31");
        all.add("D31_OTHER");
        all.add("I01");
        all.add("I02");
        all.add("I03_OTHER");
        TEMPLATE_SUBJECT_CODES = Collections.unmodifiableSet(all);
    }

    public static boolean isExpenseLineCode(String subjectCode) {
        return subjectCode == null || !subjectCode.startsWith("I");
    }

    public static boolean isExpenseParent(String subjectCode) {
        return subjectCode != null && EXPENSE_PARENT_SUBJECT_CODES.contains(subjectCode);
    }

    public static boolean isTemplateSubjectCode(String subjectCode) {
        return subjectCode != null && TEMPLATE_SUBJECT_CODES.contains(subjectCode);
    }

    public static Map<String, List<String>> expenseParentToChildrenMap() {
        return EXPENSE_PARENT_TO_CHILDREN;
    }

    /**
     * 是否计入「支出费用合计」：模板内支出类小计行（不计大类汇总、不计专项拨款）；非模板编码的行不计入，避免与历史脏数据重复加总。
     */
    public static boolean countsTowardExpenseTotal(String subjectCode) {
        if (subjectCode == null || !isExpenseLineCode(subjectCode)) {
            return false;
        }
        if (EXPENSE_PARENT_SUBJECT_CODES.contains(subjectCode)) {
            return false;
        }
        return TEMPLATE_SUBJECT_CODES.contains(subjectCode);
    }

    /**
     * 支出类明细合计（元）：不含 I 行、不计大类汇总行，与申报「项目总经费」汇总口径一致。
     */
    public static BigDecimal sumExpenseTotalYuan(List<RpmProjectBudgetItem> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal s = BigDecimal.ZERO;
        for (RpmProjectBudgetItem line : items) {
            if (!countsTowardExpenseTotal(line.getSubjectCode())) {
                continue;
            }
            if (line.getAmount() != null) {
                s = s.add(line.getAmount());
            }
        }
        return s;
    }

    /**
     * 按子类汇总回写各大类金额（元，原地修改 list 中的实体）。
     */
    public static void recomputeParentAmountsYuan(List<RpmProjectBudgetItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Map<String, RpmProjectBudgetItem> byCode = new LinkedHashMap<>();
        for (RpmProjectBudgetItem line : items) {
            if (line.getSubjectCode() != null) {
                byCode.put(line.getSubjectCode(), line);
            }
        }
        for (Map.Entry<String, List<String>> e : EXPENSE_PARENT_TO_CHILDREN.entrySet()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (String c : e.getValue()) {
                RpmProjectBudgetItem child = byCode.get(c);
                if (child != null && child.getAmount() != null) {
                    sum = sum.add(child.getAmount());
                }
            }
            RpmProjectBudgetItem parent = byCode.get(e.getKey());
            if (parent != null) {
                parent.setAmount(sum);
            }
        }
    }

    public record TemplateRow(String code, String name, int sort) {
    }

    /**
     * 与申报阶段默认模板行序一致。
     */
    public static List<TemplateRow> defaultTemplateRows() {
        List<TemplateRow> list = new ArrayList<>();
        int s = 1;
        list.add(new TemplateRow("D01", "一、研发活动直接消耗的材料、燃料和动力费用", s++));
        list.add(new TemplateRow("D02", "　1.材料", s++));
        list.add(new TemplateRow("D03", "　2.燃料", s++));
        list.add(new TemplateRow("D04", "　3.动力费用", s++));
        list.add(new TemplateRow("D01_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D05", "二、直接从事研发活动的本企业在职人员费用", s++));
        list.add(new TemplateRow("D06", "　1.工资、薪金", s++));
        list.add(new TemplateRow("D07", "　2.津贴、补贴", s++));
        list.add(new TemplateRow("D08", "　3.奖金", s++));
        list.add(new TemplateRow("D09", "　4.差旅", s++));
        list.add(new TemplateRow("D05_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D10", "三、专门用于研发活动的有关折旧费（按规定一次或分次摊入管理费的仪器和设备除外）", s++));
        list.add(new TemplateRow("D11", "　1.仪器", s++));
        list.add(new TemplateRow("D12", "　2.设备", s++));
        list.add(new TemplateRow("D10_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D13", "四、专门用于研发活动的有关租赁费", s++));
        list.add(new TemplateRow("D14", "　1.仪器", s++));
        list.add(new TemplateRow("D15", "　2.设备", s++));
        list.add(new TemplateRow("D13_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D16", "五、专门用于研发活动的有关无形资产摊销费", s++));
        list.add(new TemplateRow("D17", "　1.软件", s++));
        list.add(new TemplateRow("D18", "　2.专利权", s++));
        list.add(new TemplateRow("D19", "　3.非专利技术", s++));
        list.add(new TemplateRow("D16_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D20", "六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费", s++));
        list.add(new TemplateRow("D20_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D21", "七、研发成果论证、鉴定、评审、验收费用", s++));
        list.add(new TemplateRow("D22", "　1.论文版面费", s++));
        list.add(new TemplateRow("D23", "　2.查新费", s++));
        list.add(new TemplateRow("D24", "　3.评审费", s++));
        list.add(new TemplateRow("D21_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D25", "八、与研发活动直接相关的其它费用", s++));
        list.add(new TemplateRow("D26", "　1.新产品设计费", s++));
        list.add(new TemplateRow("D27", "　2.新工艺规程制定费", s++));
        list.add(new TemplateRow("D28", "　3.技术图书资料费", s++));
        list.add(new TemplateRow("D29", "　4.资料翻译费", s++));
        list.add(new TemplateRow("D25_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D30", "九、外委费用", s++));
        list.add(new TemplateRow("D30_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("D31", "十、劳务费用", s++));
        list.add(new TemplateRow("D31_OTHER", "　·其他（可修改费用项目名称）", s++));
        list.add(new TemplateRow("I01", "从有关部门（市场资金）取得的研究开发费专项拨款", s++));
        list.add(new TemplateRow("I02", "院取得的研究开发费专项拨款", s++));
        list.add(new TemplateRow("I03_OTHER", "其他专项拨款（可修改费用项目名称）", s++));
        return Collections.unmodifiableList(list);
    }
}
