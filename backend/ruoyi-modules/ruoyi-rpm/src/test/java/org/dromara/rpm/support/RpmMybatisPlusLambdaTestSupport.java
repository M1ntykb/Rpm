package org.dromara.rpm.support;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

/**
 * 纯 Mockito 单测里构造 {@code Wrappers.lambdaQuery/Update} 前初始化 MP lambda 列缓存。
 */
public final class RpmMybatisPlusLambdaTestSupport {

    private RpmMybatisPlusLambdaTestSupport() {
    }

    public static void init(Class<?>... entityClasses) {
        MybatisConfiguration configuration = new MybatisConfiguration();
        for (Class<?> entityClass : entityClasses) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), entityClass);
        }
    }
}
