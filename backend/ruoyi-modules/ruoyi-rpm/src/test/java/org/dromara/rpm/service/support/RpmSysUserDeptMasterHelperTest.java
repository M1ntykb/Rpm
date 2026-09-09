package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.system.domain.SysDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysUserDeptMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmSysUserDeptMasterHelperTest {

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysDeptMapper deptMapper;
    @Mock
    private SysUserDeptMapper userDeptMapper;

    @InjectMocks
    private RpmSysUserDeptMasterHelper helper;

    @Test
    void selectDeptLeaderIdsById_shouldRouteToMasterRequiresNew() throws NoSuchMethodException {
        Method method = RpmSysUserDeptMasterHelper.class.getMethod("selectDeptLeaderIdsById", Long.class);
        DS ds = method.getAnnotation(DS.class);
        Transactional tx = method.getAnnotation(Transactional.class);
        assertEquals("master", ds.value());
        assertEquals(Propagation.REQUIRES_NEW, tx.propagation());
        assertTrue(tx.readOnly());
    }

    @Test
    void selectDeptLeaderIdsById_shouldPreferUserDeptLeaders() {
        when(userDeptMapper.selectLeaderUserIdsByDeptId(10L)).thenReturn(List.of(101L, 102L));

        assertEquals(List.of(101L, 102L), helper.selectDeptLeaderIdsById(10L));
        verify(deptMapper, never()).selectOne(any());
    }

    @Test
    void selectDeptLeaderIdsById_shouldFallbackToSysDeptLeader() {
        when(userDeptMapper.selectLeaderUserIdsByDeptId(10L)).thenReturn(List.of());
        SysDept dept = new SysDept();
        dept.setDeptId(10L);
        dept.setLeader(99L);
        when(deptMapper.selectOne(any())).thenReturn(dept);

        assertEquals(List.of(99L), helper.selectDeptLeaderIdsById(10L));
    }

    @Test
    void selectDeptLeaderIdsById_shouldReturnEmptyWhenNoLeader() {
        when(userDeptMapper.selectLeaderUserIdsByDeptId(10L)).thenReturn(List.of());
        when(deptMapper.selectOne(any())).thenReturn(null);

        assertEquals(List.of(), helper.selectDeptLeaderIdsById(10L));
        assertEquals(List.of(), helper.selectDeptLeaderIdsById(null));
    }
}
