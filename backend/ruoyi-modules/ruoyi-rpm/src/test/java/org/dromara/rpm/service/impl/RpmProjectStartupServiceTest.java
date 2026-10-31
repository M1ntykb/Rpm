package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.bo.RpmProjectStartupConfirmBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.service.IRpmProjectMilestoneService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStartupService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStartupServiceTest {
    @Mock private RpmProjectMapper projectMapper;
    @Mock private RpmProjectMilestoneMapper milestoneMapper;
    @Mock private IRpmProjectService projectService;
    @Mock private IRpmProjectMilestoneService milestoneService;
    @InjectMocks private RpmProjectStartupService service;

    @Test
    void previewDoesNotWriteAndUsesProjectDates() {
        when(projectMapper.selectById(42L)).thenReturn(project());
        when(milestoneMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        var plan = service.preview(42L);
        assertEquals(3, plan.getMilestones().size());
        assertEquals(day("2026-12-31"), plan.getMilestones().getLast().getPlanDate());
        assertFalse(plan.getMilestones().getFirst().isExisting());
        verifyNoInteractions(milestoneService);
    }

    @Test
    void shortProjectKeepsOpeningBeforeMidtermAndAllSuggestionsWithinItsPeriod() {
        RpmProject project = project();
        project.setPlanEndDate(day("2026-01-21"));
        when(projectMapper.selectById(42L)).thenReturn(project);
        when(milestoneMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        var rows = service.preview(42L).getMilestones();
        assertFalse(rows.get(0).getPlanDate().after(rows.get(1).getPlanDate()));
        assertFalse(rows.get(1).getPlanDate().after(rows.get(2).getPlanDate()));
        for (var row : rows) {
            assertFalse(row.getPlanDate().before(project.getPlanStartDate()));
            assertFalse(row.getPlanDate().after(project.getPlanEndDate()));
        }
    }

    @Test
    void repeatedConfirmCreatesMilestonesOnlyOnce() {
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(project());
        List<RpmProjectMilestone> rows = new ArrayList<>();
        when(milestoneMapper.selectList(any(Wrapper.class))).thenAnswer(invocation -> new ArrayList<>(rows));
        when(milestoneService.insertByBo(any())).thenAnswer(invocation -> {
            RpmProjectMilestoneBo bo = invocation.getArgument(0);
            RpmProjectMilestone row = new RpmProjectMilestone();
            row.setMilestoneName(bo.getMilestoneName());
            row.setMilestoneType(bo.getMilestoneType());
            row.setRemark(bo.getRemark());
            rows.add(row);
            return true;
        });
        RpmProjectStartupConfirmBo request = request("MID_TERM", "2026-06-30");
        assertEquals(1, service.confirm(request));
        assertEquals(0, service.confirm(request));
        verify(milestoneService, times(1)).insertByBo(any());
        verify(projectMapper, times(2)).selectByIdForUpdate(42L);
    }

    @Test
    void invalidDatesCannotWriteMilestones() {
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(project());
        when(milestoneMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        assertThrows(ServiceException.class, () -> service.confirm(request("MID_TERM", "2027-01-01")));
        verifyNoInteractions(milestoneService);
    }

    @Test
    void unauthorizedProjectNeverLocksOrReadsMilestones() {
        doThrow(new ServiceException("无项目权限")).when(projectService).ensureProjectWriteAffiliated(42L);
        assertThrows(ServiceException.class, () -> service.confirm(request("MID_TERM", "2026-06-30")));
        verifyNoInteractions(projectMapper, milestoneMapper, milestoneService);
    }

    private static RpmProject project() {
        RpmProject project = new RpmProject();
        project.setProjectId(42L);
        project.setProjectStatus("IN_PROGRESS");
        project.setPlanStartDate(day("2026-01-01"));
        project.setPlanEndDate(day("2026-12-31"));
        return project;
    }

    private static RpmProjectStartupConfirmBo request(String key, String date) {
        RpmProjectStartupConfirmBo bo = new RpmProjectStartupConfirmBo();
        bo.setProjectId(42L);
        RpmProjectStartupConfirmBo.Item item = new RpmProjectStartupConfirmBo.Item();
        item.setTaskKey(key);
        item.setMilestoneName("中期检查");
        item.setPlanDate(day(date));
        bo.setMilestones(List.of(item));
        return bo;
    }

    private static Date day(String value) {
        return Date.from(LocalDate.parse(value).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
