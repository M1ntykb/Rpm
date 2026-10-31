package org.dromara.rpm.mapper;

import org.dromara.common.mybatis.aspect.DataPermissionPointcutAdvisor;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RpmProjectMapperVoPermissionTest {

    @AfterEach
    void clearPermission() {
        DataPermissionHelper.removePermission();
    }

    @Test
    void voDetailCarriesPermissionThroughNestedMapperDefaultMethods() {
        AtomicInteger queries = new AtomicInteger();
        assertNull(mapper(queries, false).selectVoById(123L));
        assertEquals(1, queries.get());
        assertNull(DataPermissionHelper.getPermission());
    }

    @Test
    void voBatchCarriesPermissionThroughNestedMapperDefaultMethods() {
        AtomicInteger queries = new AtomicInteger();
        assertEquals(List.of(), mapper(queries, false).selectVoByIds(List.of(123L)));
        assertEquals(1, queries.get());
        assertNull(DataPermissionHelper.getPermission());
    }

    @Test
    void failingVoReadDoesNotLeakPermissionIntoFollowingQueries() {
        AtomicInteger queries = new AtomicInteger();
        assertThrows(IllegalStateException.class, () -> mapper(queries, true).selectVoById(123L));
        assertEquals(1, queries.get());
        assertNull(DataPermissionHelper.getPermission());
    }

    private RpmProjectMapper mapper(AtomicInteger queries, boolean fail) {
        // 模拟 MyBatis 的接口默认方法分派，外层使用生产环境相同的真实 Spring 权限切面。
        RpmProjectMapper target = (RpmProjectMapper) Proxy.newProxyInstance(
            RpmProjectMapper.class.getClassLoader(), new Class<?>[]{RpmProjectMapper.class},
            (proxy, method, args) -> {
                if ("currentVoClass".equals(method.getName())) {
                    return RpmProjectVo.class;
                }
                if ("selectById".equals(method.getName()) || "selectByIds".equals(method.getName())) {
                    queries.incrementAndGet();
                    assertNotNull(DataPermissionHelper.getPermission(), "VO 内部 SQL 执行时必须保留数据权限");
                    if (fail) {
                        throw new IllegalStateException("query failed");
                    }
                    return "selectByIds".equals(method.getName()) ? List.of() : null;
                }
                if (method.isDefault()) {
                    return InvocationHandler.invokeDefault(proxy, method, args);
                }
                if ("toString".equals(method.getName())) {
                    return "test MyBatis mapper";
                }
                throw new UnsupportedOperationException(method.toString());
            });
        ProxyFactory factory = new ProxyFactory();
        factory.setInterfaces(RpmProjectMapper.class);
        factory.setTarget(target);
        factory.addAdvisor(new DataPermissionPointcutAdvisor());
        return (RpmProjectMapper) factory.getProxy();
    }
}
