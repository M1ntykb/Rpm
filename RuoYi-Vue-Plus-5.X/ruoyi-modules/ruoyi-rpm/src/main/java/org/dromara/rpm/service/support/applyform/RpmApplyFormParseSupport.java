package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

/**
 * 申报表解析结果通用后处理（成员数量提示等）。
 */
final class RpmApplyFormParseSupport {

    private RpmApplyFormParseSupport() {
    }

    static void applyMemberListHints(RpmApplyFormParseVo vo, ParseOptions opts) {
        if (vo == null || opts == null || vo.getMemberList() == null || vo.getMemberList().isEmpty()) {
            return;
        }
        int count = vo.getMemberList().size();
        int maxHint = opts.getMaxMembersHint();
        if (maxHint > 0 && count > maxHint) {
            vo.getParseNotes().add(
                "识别到 " + count + " 名成员，超过建议上限 " + maxHint + " 人，请人工删减核对");
        }
        long distinctNames = vo.getMemberList().stream()
            .map(m -> StringUtils.trim(m.getName()))
            .filter(StringUtils::isNotBlank)
            .distinct()
            .count();
        if (distinctNames < count) {
            vo.getParseNotes().add("成员表存在重复姓名，已保留字段较完整的一条，请人工核对");
        }
    }
}
