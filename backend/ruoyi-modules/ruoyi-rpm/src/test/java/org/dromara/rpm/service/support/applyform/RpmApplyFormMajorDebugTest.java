package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 调试：直接测试聚类 buffer 的解析结果，定位 专业(major) 字段丢失原因。
 */
@Tag("dev")
class RpmApplyFormMajorDebugTest {

    @Test
    void debugClusteredBuffers() throws Exception {
        String block = """
            项目组主要成员情况

            在本项目中所

            姓名 性别 年龄 学历 专业 职称 职务

            起的主要作用

            袁恺擘 男 23 本科 软件工程 技术员 项目负责

            硕士研 矿物学、岩石

            孙江浩 男 33 中级工程师 主任助理 技术顾问

            究生 学、矿床学

            硕士研 地下水科学与

            章爱卫 男 41 高级工程师 主任工程师 技术顾问

            究生 工程

            硕士研 正高级工程

            高学通 男 41 地质工程 主任工程师 技术顾问

            究生 师

            博士研 地下水科学与

            柴陆军 男 43 高级工程师 技术员 综合研究

            究生 工程

            计算机科学与

            姜关涛 男 30 本科 技术员 综合研究

            技术

            计算机科学与

            魏庆云 男 38 本科 技术员 综合研究

            技术

            计算机科学与

            吴海霆 男 36 本科 技术员 综合研究

            技术

            科研项目费用预算表
            """;

        // Call clusterMemberLineBuffers via reflection
        Method clusterMethod = RpmApplyFormMemberParser.class
            .getDeclaredMethod("clusterMemberLineBuffers", String.class, boolean.class);
        clusterMethod.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<String> buffers = (List<String>) clusterMethod.invoke(null, block, false);

        System.out.println("=== Clustered buffers (ocrPrepare=false) ===");
        for (int i = 0; i < buffers.size(); i++) {
            System.out.println("Buffer[" + i + "]: [" + buffers.get(i) + "]");
        }

        // Call parseMemberBufferRelaxed via reflection for each buffer
        Method parseMethod = RpmApplyFormMemberParser.class
            .getDeclaredMethod("parseMemberBufferRelaxed", String.class, boolean.class);
        parseMethod.setAccessible(true);

        System.out.println("\n=== Parsed results (ocrPrepare=false) ===");
        for (String buf : buffers) {
            RpmProjectMemberBo row = (RpmProjectMemberBo) parseMethod.invoke(null, buf, false);
            if (row != null) {
                System.out.println("  " + row.getName()
                    + " | edu=" + row.getEducation()
                    + " | major=" + row.getMajor()
                    + " | title=" + row.getTitle()
                    + " | pos=" + row.getPosition()
                    + " | role=" + row.getProjectRole());
            } else {
                System.out.println("  (null)");
            }
        }

        // Also test parseMemberFromHeadAnchoredFlat directly
        Method headMethod = RpmApplyFormMemberParser.class
            .getDeclaredMethod("parseMemberFromHeadAnchoredFlat", String.class, boolean.class);
        headMethod.setAccessible(true);
        System.out.println("\n=== parseMemberFromHeadAnchoredFlat direct ===");
        for (String buf : buffers) {
            String flat = buf.replaceAll("\\R+", " ").replaceAll("\\s{2,}", " ").trim();
            RpmProjectMemberBo row = (RpmProjectMemberBo) headMethod.invoke(null, flat, false);
            if (row != null) {
                System.out.println("  " + row.getName()
                    + " | edu=" + row.getEducation()
                    + " | major=" + row.getMajor()
                    + " | title=" + row.getTitle()
                    + " | pos=" + row.getPosition()
                    + " | role=" + row.getProjectRole());
            } else {
                System.out.println("  (null) for flat=[" + flat + "]");
            }
        }
    }
}
