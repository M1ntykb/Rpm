package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.FlowInstanceBizExtDTO;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.workflow.common.RpmFlowCatalog;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 科研起流写入 {@code flow_instance_biz_ext}：主题=项目名·流程名，编号优先项目号。
 */
public final class RpmWorkflowBizExtSupport {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private RpmWorkflowBizExtSupport() {
    }

    public static void apply(StartProcessDTO dto, RpmProject project, String flowCode) {
        apply(dto, project, flowCode, null, Clock.systemDefaultZone());
    }

    public static void apply(StartProcessDTO dto, RpmProject project, String flowCode, String extraTitle) {
        apply(dto, project, flowCode, extraTitle, Clock.systemDefaultZone());
    }

    public static void apply(StartProcessDTO dto, RpmProject project, String flowCode, String extraTitle, Clock clock) {
        if (dto == null) {
            return;
        }
        FlowInstanceBizExtDTO ext = dto.getBizExt();
        ext.setBusinessTitle(buildTitle(project, flowCode, extraTitle));
        ext.setBusinessCode(buildCode(project, flowCode, extraTitle, clock));
    }

    public static String buildTitle(RpmProject project, String flowCode, String extraTitle) {
        String projectName = project == null ? "" : StringUtils.blankToDefault(project.getProjectName(), "");
        String label = RpmFlowCatalog.label(flowCode);
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(projectName)) {
            sb.append(projectName.trim());
        }
        if (StringUtils.isNotBlank(label)) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(label);
        }
        if (StringUtils.isNotBlank(extraTitle)) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(extraTitle.trim());
        }
        return sb.toString();
    }

    public static String buildCode(RpmProject project, String flowCode, String extraTitle, Clock clock) {
        if (project != null && StringUtils.isNotBlank(project.getProjectNo())) {
            return project.getProjectNo().trim();
        }
        String day = LocalDate.now(clock == null ? Clock.systemDefaultZone() : clock).format(DAY);
        String shortCode = RpmFlowCatalog.shortCode(flowCode);
        String suffix = suffixOf(project, extraTitle, flowCode);
        return "KY-" + shortCode + "-" + day + "-" + suffix;
    }

    private static String suffixOf(RpmProject project, String extraTitle, String flowCode) {
        if (project != null && project.getProjectId() != null) {
            String id = String.valueOf(project.getProjectId());
            return id.length() <= 4 ? id : id.substring(id.length() - 4);
        }
        if (StringUtils.isNotBlank(extraTitle)) {
            return Integer.toHexString(extraTitle.hashCode() & 0xffff);
        }
        return StringUtils.blankToDefault(flowCode, "0000");
    }
}
