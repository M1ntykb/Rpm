package org.dromara.system.service.impl;

import com.baomidou.dynamic.datasource.aop.DynamicDataSourceAnnotationInterceptor;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.system.domain.SysRoleDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysRoleDeptMapper;
import org.dromara.system.service.ISysDataScopeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SysDataScopeServiceTransactionTest {

    private final SysDeptMapper deptMapper = mock(SysDeptMapper.class);
    private final SysRoleDeptMapper roleDeptMapper = mock(SysRoleDeptMapper.class);
    private final Connection masterConnection = mock(Connection.class);
    private final Connection slaveConnection = mock(Connection.class);
    private AbstractRoutingDataSource routing;
    private TransactionTemplate slaveTransaction;
    private ISysDataScopeService service;

    @BeforeEach
    void setUp() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(),
            "SysDataScopeServiceTransactionTest"), SysRoleDept.class);
        DataSource master = mock(DataSource.class);
        DataSource slave = mock(DataSource.class);
        when(master.getConnection()).thenReturn(masterConnection);
        when(slave.getConnection()).thenReturn(slaveConnection);
        when(masterConnection.getAutoCommit()).thenReturn(true);
        when(slaveConnection.getAutoCommit()).thenReturn(true);
        routing = new AbstractRoutingDataSource() {
            @Override
            protected Object determineCurrentLookupKey() {
                return DynamicDataSourceContextHolder.peek();
            }
        };
        routing.setTargetDataSources(Map.of("master", master, "slave", slave));
        routing.setDefaultTargetDataSource(master);
        routing.afterPropertiesSet();
        DataSourceTransactionManager manager = new DataSourceTransactionManager(routing);
        slaveTransaction = new TransactionTemplate(manager);
        ProxyFactory proxy = new ProxyFactory(new SysDataScopeServiceImpl(roleDeptMapper, deptMapper));
        proxy.addAdvice(new DynamicDataSourceAnnotationInterceptor(true, null));
        proxy.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        service = (ISysDataScopeService) proxy.getProxy();
        when(deptMapper.selectDeptAndChildById(anyLong())).thenAnswer(invocation -> {
            assertSame(masterConnection, DataSourceUtils.getConnection(routing),
                "部门权限查询必须使用主库连接，不能复用外层从库连接");
            return List.of(103L, 104L);
        });
    }

    @AfterEach
    void clearDataSourceContext() {
        DynamicDataSourceContextHolder.clear();
    }

    @Test
    void departmentReadsUseMasterAndResumeSlaveTransaction() {
        inSlaveTransaction(() -> {
            assertEquals("103,104", service.getDeptAndChild(103L));
            assertEquals("103,104", service.getDeptAndChildByIds(List.of(103L, 104L)));
        });
    }

    @Test
    void customRoleScopeUsesMasterAndResumesSlaveTransaction() {
        SysRoleDept row = new SysRoleDept();
        row.setDeptId(103L);
        when(roleDeptMapper.selectList(any())).thenAnswer(invocation -> {
            assertSame(masterConnection, DataSourceUtils.getConnection(routing));
            return List.of(row);
        });
        inSlaveTransaction(() -> assertEquals("103", service.getRoleCustom(2001L)));
    }

    @Test
    void failedMasterReadStillRestoresSlaveTransaction() {
        when(deptMapper.selectDeptAndChildById(105L)).thenThrow(new IllegalStateException("query failed"));
        inSlaveTransaction(() -> assertThrows(IllegalStateException.class,
            () -> service.getDeptAndChildByIds(List.of(105L))));
    }

    private void inSlaveTransaction(Runnable action) {
        DynamicDataSourceContextHolder.push("slave");
        try {
            slaveTransaction.executeWithoutResult(status -> {
                assertSame(slaveConnection, DataSourceUtils.getConnection(routing));
                action.run();
                assertSame(slaveConnection, DataSourceUtils.getConnection(routing),
                    "权限查询结束后必须恢复原从库事务");
                assertEquals("slave", DynamicDataSourceContextHolder.peek());
            });
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }
}
