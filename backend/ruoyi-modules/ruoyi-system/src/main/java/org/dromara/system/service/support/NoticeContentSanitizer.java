package org.dromara.system.service.support;

import org.dromara.common.core.utils.StringUtils;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

/**
 * 通知公告富文本白名单清洗器。
 */
@Component
public class NoticeContentSanitizer {

    private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
        .allowElements(
            "p", "br", "strong", "b", "em", "i", "u", "s",
            "ul", "ol", "li", "blockquote", "pre", "code",
            "h1", "h2", "h3", "h4", "h5", "h6",
            "table", "thead", "tbody", "tr", "th", "td",
            "a", "img", "span")
        .allowAttributes("href", "title").onElements("a")
        .allowAttributes("src", "alt", "title", "width", "height").onElements("img")
        .allowAttributes("colspan", "rowspan").onElements("th", "td")
        .allowUrlProtocols("https", "mailto")
        .requireRelNofollowOnLinks()
        .toFactory();

    public String sanitize(String html) {
        if (StringUtils.isBlank(html)) {
            return html;
        }
        return POLICY.sanitize(html);
    }
}
