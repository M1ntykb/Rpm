package org.dromara.rpm.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.service.support.applyform.RpmApplyFormMemberVocabulary;
import org.springframework.stereotype.Component;

/**
 * 启动时根据 {@code rpm.apply-form} 配置装载成员表解析词表。
 */
@Component
@RequiredArgsConstructor
public class RpmApplyFormVocabularyConfigurer {

    private final RpmApplyFormOcrProperties applyFormProperties;

    @PostConstruct
    void installVocabulary() {
        RpmApplyFormMemberVocabulary.install(RpmApplyFormMemberVocabulary.fromProperties(applyFormProperties));
    }
}
