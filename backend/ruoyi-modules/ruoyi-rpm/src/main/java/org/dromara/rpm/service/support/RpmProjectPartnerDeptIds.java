package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 由申报成员所在部门推导 {@code rpm_project.partner_dept_ids}（排除申报人部门与承担部门）。
 */
public final class RpmProjectPartnerDeptIds {

    private RpmProjectPartnerDeptIds() {
    }

    public static String join(Long applicantDeptId, Long undertakingDeptId, List<RpmProjectMemberBo> members) {
        Set<Long> home = new LinkedHashSet<>();
        if (applicantDeptId != null) {
            home.add(applicantDeptId);
        }
        if (undertakingDeptId != null) {
            home.add(undertakingDeptId);
        }
        if (members == null || members.isEmpty()) {
            return null;
        }
        Set<Long> partners = new LinkedHashSet<>();
        for (RpmProjectMemberBo row : members) {
            if (row == null || row.getDeptId() == null) {
                continue;
            }
            if (!home.contains(row.getDeptId())) {
                partners.add(row.getDeptId());
            }
        }
        if (partners.isEmpty()) {
            return null;
        }
        return partners.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
