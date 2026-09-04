package org.dromara.common.mybatis.handler;

/**
 * 数据访问异常对客户端的固定文案（不回显 SQL/表名/驱动信息）。
 */
public final class DbAccessErrorMessages {

    private DbAccessErrorMessages() {
    }

    public static final String DUPLICATE_KEY = "数据库中已存在该记录，请联系管理员确认";
    public static final String DATASOURCE_NOT_FOUND = "未找到数据源，请联系管理员确认";
    public static final String UNAVAILABLE = "数据服务暂不可用，请稍后重试";
    public static final String ACCESS_ERROR = "数据访问异常，请稍后重试";
}
