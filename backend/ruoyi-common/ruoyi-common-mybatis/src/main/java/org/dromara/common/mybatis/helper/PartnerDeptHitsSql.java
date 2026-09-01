package org.dromara.common.mybatis.helper;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import org.dromara.common.core.utils.StringUtils;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 逗号分隔协作部门列与当前用户组织的命中 SQL（供数据权限 SpEL 拼接）。
 * 未配置列名或无组织时返回 {@code 1 = 0}，不改变原有部门/本人条件。
 */
public final class PartnerDeptHitsSql {

    private static final Pattern SAFE_COLUMN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    private PartnerDeptHitsSql() {
    }

    public static String build(String column, Collection<Long> deptIds) {
        if (StringUtils.isBlank(column) || !SAFE_COLUMN.matcher(column).matches()) {
            return "1 = 0";
        }
        if (CollUtil.isEmpty(deptIds)) {
            return "1 = 0";
        }
        Set<Long> ids = deptIds.stream()
            .filter(ObjectUtil::isNotNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        if (ids.isEmpty()) {
            return "1 = 0";
        }
        return ids.stream()
            .map(id -> "find_in_set('" + id + "' , " + column + ") <> 0")
            .collect(Collectors.joining(" OR ", "(", ")"));
    }
}
