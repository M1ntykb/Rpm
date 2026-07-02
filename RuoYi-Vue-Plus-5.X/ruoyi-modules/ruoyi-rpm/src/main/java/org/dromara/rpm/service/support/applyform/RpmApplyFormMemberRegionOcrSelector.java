package org.dromara.rpm.service.support.applyform;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.util.List;

/** 成员区裁剪 OCR 结果评分与选优。 */
final class RpmApplyFormMemberRegionOcrSelector {

    record Band(float top, float bottom) {
    }

    private static final Band[] DEFAULT_BANDS = {
        new Band(0.52f, 0.84f),
        new Band(0.48f, 0.80f),
        new Band(0.56f, 0.88f),
        new Band(0.60f, 0.92f),
        new Band(0.38f, 0.97f),
        new Band(0.42f, 0.95f),
        new Band(0.35f, 0.72f),
        new Band(0.68f, 0.96f),
    };

    private RpmApplyFormMemberRegionOcrSelector() {
    }

    static Band[] defaultBands() {
        return DEFAULT_BANDS;
    }

    static int score(String ocrText) {
        if (StringUtils.isBlank(ocrText)) {
            return 0;
        }
        String prepared = RpmApplyFormOcrTextNormalizer.prepareRaw(ocrText);
        int score = 0;
        if (prepared.contains("主要成员")) {
            score += 15;
        }
        if (prepared.contains("姓名") && prepared.contains("性别")) {
            score += 12;
        }
        score += countChar(prepared, '男') * 4;
        score += countChar(prepared, '女') * 4;
        if (prepared.contains("项目负责") || prepared.contains("项目负责人") || prepared.contains("技术顾问")
            || prepared.contains("综合研究")) {
            score += 8;
        }
        if (prepared.contains("本科") || prepared.contains("硕士") || prepared.contains("博士")) {
            score += 4;
        }
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(
            RpmApplyFormOcrTextNormalizer.wrapMemberRegionOcr(ocrText));
        score += members.size() * 25;
        if (members.size() >= 4) {
            score += 20;
        }
        return score;
    }

    static boolean isUsable(int score) {
        return score >= 4;
    }

    private static int countChar(String text, char c) {
        int n = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }
}
