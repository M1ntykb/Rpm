package org.dromara.rpm.service.support;

import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysUserDeptMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmNoticeAudienceResolverTest {

    @Mock
    private SysDeptMapper deptMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysUserDeptMapper userDeptMapper;

    @InjectMocks
    private RpmNoticeAudienceResolver resolver;

    @Test
    void expandDeptIdsWithChildren_shouldUnionSelfAndChildren() {
        when(deptMapper.selectDeptAndChildById(100L)).thenReturn(List.of(100L, 101L, 102L));
        when(deptMapper.selectDeptAndChildById(200L)).thenReturn(List.of(200L));

        Set<Long> ids = resolver.expandDeptIdsWithChildren(List.of(100L, 200L));
        assertEquals(Set.of(100L, 101L, 102L, 200L), ids);
    }

    @Test
    void expandDeptIdsWithChildren_empty_shouldReturnEmpty() {
        assertTrue(resolver.expandDeptIdsWithChildren(List.of()).isEmpty());
        assertTrue(resolver.expandDeptIdsWithChildren(null).isEmpty());
    }
}
