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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 《科研项目费用预算表》科目结构：与申报阶段 {@code RpmProjectApplyBudgetServiceImpl} 口径一致。
 */
public final class RpmApplyBudgetSubjectRules {

    private RpmApplyBudgetSubjectRules() {
    }

    /**
     * OTHER 族合法编码：基码本身，或 {@code _}+整数且 ≥ 2（禁止前导 0）。
     */
    private static final Pattern OTHER_FAMILY_PATTERN =
        Pattern.compile("^(D\\d+|I03)_OTHER(_([2-9]|[1-9]\\d+))?$");

    /** 各大类「其他」族基码（不含后缀编号） */
    public static final Set<String> OTHER_FAMILY_BASES;

    static {
        Set<String> bases = new LinkedHashSet<>();
        bases.add("D01_OTHER");
        bases.add("D05_OTHER");
        bases.add("D10_OTHER");
        bases.add("D13_OTHER");
        bases.add("D16_OTHER");
        bases.add("D20_OTHER");
        bases.add("D21_OTHER");
        bases.add("D25_OTHER");
        bases.add("D30_OTHER");
        bases.add("D31_OTHER");
        bases.add("I03_OTHER");
        OTHER_FAMILY_BASES = Collections.unmodifiableSet(bases);
    }

    /**
     * 支出大类 → 固定子项（不含 OTHER 族；OTHER 行由 {@link #recomputeParentAmountsYuan} 按族动态汇总）。
     * D20/D30/D31 为独立叶子（可自身填报金额），不是大类汇总行；其 OTHER 族与主行并列计入支出。
     */
    private static final Map<String, List<String>> EXPENSE_PARENT_TO_CHILDREN;

    static {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("D01", List.of("D02", "D03", "D04"));
        m.put("D05", List.of("D06", "D07", "D08", "D09"));
        m.put("D10", List.of("D11", "D12"));
        m.put("D13", List.of("D14", "D15"));
        m.put("D16", List.of("D17", "D18", "D19"));
        m.put("D21", List.of("D22", "D23", "D24"));
        m.put("D25", List.of("D26", "D27", "D28", "D29"));
        EXPENSE_PARENT_TO_CHILDREN = Collections.unmodifiableMap(m);
    }

    public static final Set<String> EXPENSE_PARENT_SUBJECT_CODES =
        Collections.unmodifiableSet(EXPENSE_PARENT_TO_CHILDREN.keySet());

    /** 无固定子项的独立叶子科目（与 OTHER 族并列展示，自身金额计入支出合计） */
    private static final List<String> STANDALONE_LEAF_SUBJECT_CODES = List.of("D20", "D30", "D31");

    /**
     * 固定模板科目编码（必填唯一；不含 OTHER 族基码）。
     */
    public static final Set<String> FIXED_TEMPLATE_SUBJECT_CODES;

    static {
        Set<String> fixed = new LinkedHashSet<>();
        fixed.addAll(EXPENSE_PARENT_TO_CHILDREN.keySet());
        for (List<String> children : EXPENSE_PARENT_TO_CHILDREN.values()) {
            fixed.addAll(children);
        }
        fixed.addAll(STANDALONE_LEAF_SUBJECT_CODES);
        fixed.add("I01");
        fixed.add("I02");
        FIXED_TEMPLATE_SUBJECT_CODES = Collections.unmodifiableSet(fixed);
    }

    /**
     * 现为固定模板集合别名（不含 OTHER 族）；请优先使用 {@link #FIXED_TEMPLATE_SUBJECT_CODES}。
     * 合法科目判定请用 {@link #isKnownSubjectCode} / {@link #isTemplateSubjectCode}。
     */
    public static final Set<String> TEMPLATE_SUBJECT_CODES = FIXED_TEMPLATE_SUBJECT_CODES;

    public static boolean isExpenseLineCode(String subjectCode) {
        return subjectCode == null || !subjectCode.startsWith("I");
    }

    public static boolean isExpenseParent(String subjectCode) {
        return subjectCode != null && EXPENSE_PARENT_SUBJECT_CODES.contains(subjectCode);
    }

    public static boolean isOtherFamilyCode(String subjectCode) {
        if (subjectCode == null || !OTHER_FAMILY_PATTERN.matcher(subjectCode).matches()) {
            return false;
        }
        String base = otherFamilyBase(subjectCode);
        return OTHER_FAMILY_BASES.contains(base);
    }

    /**
     * 返回 OTHER 族基码（如 {@code D16_OTHER_2} → {@code D16_OTHER}）；非法编码返回 {@code null}。
     */
    public static String otherFamilyBase(String subjectCode) {
        if (subjectCode == null) {
            return null;
        }
        Matcher m = OTHER_FAMILY_PATTERN.matcher(subjectCode);
        if (!m.matches()) {
            return null;
        }
        return m.group(1) + "_OTHER";
    }

    /**
     * 在已用编码集合上分配下一 OTHER 族编码：基码未占用则返回基码，否则取已用最大后缀 + 1。
     */
    public static String nextOtherFamilyCode(String base, Set<String> usedCodes) {
        if (base == null || !OTHER_FAMILY_BASES.contains(base)) {
            return null;
        }
        Set<String> used = usedCodes == null ? Set.of() : usedCodes;
        if (!used.contains(base)) {
            return base;
        }
        int maxSuffix = 1;
        String prefix = base + "_";
        for (String code : used) {
            if (code == null || !code.startsWith(prefix)) {
                continue;
            }
            String suffixPart = code.substring(prefix.length());
            if (!suffixPart.matches("[2-9]|[1-9]\\d+")) {
                continue;
            }
            int n = Integer.parseInt(suffixPart);
            if (n > maxSuffix) {
                maxSuffix = n;
            }
        }
        return base + "_" + (maxSuffix + 1);
    }

    /** 固定模板科目，或合法 OTHER 族编码。 */
    public static boolean isKnownSubjectCode(String subjectCode) {
        if (subjectCode == null) {
            return false;
        }
        return FIXED_TEMPLATE_SUBJECT_CODES.contains(subjectCode) || isOtherFamilyCode(subjectCode);
    }

    /**
     * 是否为合法科目编码（固定模板或 OTHER 族）。保留旧方法名供调用方使用。
     */
    public static boolean isTemplateSubjectCode(String subjectCode) {
        return isKnownSubjectCode(subjectCode);
    }

    public static Map<String, List<String>> expenseParentToChildrenMap() {
        return EXPENSE_PARENT_TO_CHILDREN;
    }

    /**
     * 是否计入「支出费用合计」：固定叶子（非大类汇总）或支出类 OTHER 族叶子；不计专项拨款 I*。
     */
    public static boolean countsTowardExpenseTotal(String subjectCode) {
        if (subjectCode == null || !isExpenseLineCode(subjectCode)) {
            return false;
        }
        if (EXPENSE_PARENT_SUBJECT_CODES.contains(subjectCode)) {
            return false;
        }
        if (isOtherFamilyCode(subjectCode)) {
            return true;
        }
        return FIXED_TEMPLATE_SUBJECT_CODES.contains(subjectCode);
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
     * 父类合计 = 固定子项 + 该大类 OTHER 族全部行。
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
            String parentCode = e.getKey();
            BigDecimal sum = BigDecimal.ZERO;
            for (String c : e.getValue()) {
                RpmProjectBudgetItem child = byCode.get(c);
                if (child != null && child.getAmount() != null) {
                    sum = sum.add(child.getAmount());
                }
            }
            String otherBase = parentCode + "_OTHER";
            for (RpmProjectBudgetItem line : items) {
                String code = line.getSubjectCode();
                if (code == null || !isOtherFamilyCode(code)) {
                    continue;
                }
                if (!otherBase.equals(otherFamilyBase(code))) {
                    continue;
                }
                if (line.getAmount() != null) {
                    sum = sum.add(line.getAmount());
                }
            }
            RpmProjectBudgetItem parent = byCode.get(parentCode);
            if (parent != null) {
                parent.setAmount(sum);
            }
        }
    }

    public record TemplateRow(String code, String name, int sort) {
    }

    /**
     * 与申报阶段默认模板行序一致（不再预置 *_OTHER 行）。
     */
    public static List<TemplateRow> defaultTemplateRows() {
        List<TemplateRow> list = new ArrayList<>();
        int s = 1;
        list.add(new TemplateRow("D01", "总计", s++));
        list.add(new TemplateRow("D02", "材料", s++));
        list.add(new TemplateRow("D03", "燃料", s++));
        list.add(new TemplateRow("D04", "动力费用", s++));
        list.add(new TemplateRow("D05", "总计", s++));
        list.add(new TemplateRow("D06", "工资、薪金", s++));
        list.add(new TemplateRow("D07", "津贴、补贴", s++));
        list.add(new TemplateRow("D08", "奖金", s++));
        list.add(new TemplateRow("D09", "差旅", s++));
        list.add(new TemplateRow("D10", "总计", s++));
        list.add(new TemplateRow("D11", "仪器", s++));
        list.add(new TemplateRow("D12", "设备", s++));
        list.add(new TemplateRow("D13", "总计", s++));
        list.add(new TemplateRow("D14", "仪器", s++));
        list.add(new TemplateRow("D15", "设备", s++));
        list.add(new TemplateRow("D16", "总计", s++));
        list.add(new TemplateRow("D17", "软件", s++));
        list.add(new TemplateRow("D18", "专利权", s++));
        list.add(new TemplateRow("D19", "非专利技术", s++));
        list.add(new TemplateRow("D20", "六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费", s++));
        list.add(new TemplateRow("D21", "总计", s++));
        list.add(new TemplateRow("D22", "论文版面费", s++));
        list.add(new TemplateRow("D23", "查新费", s++));
        list.add(new TemplateRow("D24", "评审费", s++));
        list.add(new TemplateRow("D25", "总计", s++));
        list.add(new TemplateRow("D26", "新产品设计费", s++));
        list.add(new TemplateRow("D27", "新工艺规程制定费", s++));
        list.add(new TemplateRow("D28", "技术图书资料费", s++));
        list.add(new TemplateRow("D29", "资料翻译费", s++));
        list.add(new TemplateRow("D30", "九、外委费用", s++));
        list.add(new TemplateRow("D31", "十、劳务费用", s++));
        list.add(new TemplateRow("I01", "从有关部门（市场资金）取得的研究开发费专项拨款", s++));
        list.add(new TemplateRow("I02", "院取得的研究开发费专项拨款", s++));
        return Collections.unmodifiableList(list);
    }
}
