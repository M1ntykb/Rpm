package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmInvoiceRecord;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectContract;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.RpmProjectUpgrade;

/**
 * 将项目主表上的数据权限字段冗余到子表，与 {@code RpmProjectMapper} 的
 * {@code undertaking_dept_id} / {@code leader_user_id} 口径一致（见 docs/rpm_role_permission_matrix.md）。
 */
public final class RpmProjectDataScopeSync {

    private RpmProjectDataScopeSync() {
    }

    public static void fromProject(RpmProject project, RpmProjectBudget target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectBudgetItem target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmBudgetExecution target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectClosure target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectChange target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectStatusRequest target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectAcceptance target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectApproval target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectTerminate target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectClosureRequest target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmInvoiceRecord target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectContract target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }

    public static void fromProject(RpmProject project, RpmProjectUpgrade target) {
        if (project == null || target == null) {
            return;
        }
        target.setUndertakingDeptId(project.getUndertakingDeptId());
        target.setLeaderUserId(project.getLeaderUserId());
    }
}
