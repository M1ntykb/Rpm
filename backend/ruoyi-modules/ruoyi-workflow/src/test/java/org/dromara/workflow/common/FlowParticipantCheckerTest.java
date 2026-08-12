package org.dromara.workflow.common;

import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.service.UserService;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 参与者判定测试：运行中 flow_user（办理/抄送）+ 历史 flow_his_task（approver/collaborator）。
 */
@Tag("dev")
class FlowParticipantCheckerTest {

    private static final Long INSTANCE_ID = 100L;
    private static final String USER_1 = "1001";

    @Mock
    private FlowTaskMapper flowTaskMapper;
    @Mock
    private FlowHisTaskMapper flowHisTaskMapper;
    @Mock
    private UserService flowUserService;

    private FlowParticipantChecker checker;
    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        checker = new FlowParticipantChecker(flowTaskMapper, flowHisTaskMapper, flowUserService);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    private static FlowTask runningTask(long id) {
        FlowTask task = new FlowTask();
        task.setId(id);
        task.setInstanceId(INSTANCE_ID);
        return task;
    }

    private static User participantUser(String processedBy) {
        User user = mock(User.class);
        when(user.getProcessedBy()).thenReturn(processedBy);
        return user;
    }

    @Test
    void runningAssigneeShouldBeParticipant() {
        when(flowTaskMapper.selectList(any())).thenReturn(List.of(runningTask(1L)));
        User participant = participantUser(USER_1);
        when(flowUserService.getByAssociateds(List.of(1L))).thenReturn(List.of(participant));

        assertTrue(checker.isParticipant(INSTANCE_ID, USER_1));
        // 运行中已命中，不再查历史
        verifyNoInteractions(flowHisTaskMapper);
    }

    @Test
    void historicalApproverShouldBeParticipant() {
        // 任务完成后 flow_user 行已被引擎删除，只能从历史任务识别
        when(flowTaskMapper.selectList(any())).thenReturn(List.of());
        FlowHisTask his = new FlowHisTask();
        his.setApprover(USER_1);
        when(flowHisTaskMapper.selectList(any())).thenReturn(List.of(his));

        assertTrue(checker.isParticipant(INSTANCE_ID, USER_1));
    }

    @Test
    void historicalCollaboratorInCsvShouldBeParticipant() {
        when(flowTaskMapper.selectList(any())).thenReturn(List.of());
        FlowHisTask his = new FlowHisTask();
        his.setApprover("2001");
        his.setCollaborator("2002, " + USER_1 + " ,2003");
        when(flowHisTaskMapper.selectList(any())).thenReturn(List.of(his));

        assertTrue(checker.isParticipant(INSTANCE_ID, USER_1));
    }

    @Test
    void unrelatedUserShouldNotBeParticipant() {
        when(flowTaskMapper.selectList(any())).thenReturn(List.of(runningTask(2L)));
        User other = participantUser("9999");
        when(flowUserService.getByAssociateds(List.of(2L))).thenReturn(List.of(other));
        FlowHisTask his = new FlowHisTask();
        his.setApprover("2001");
        his.setCollaborator("2002,2003");
        when(flowHisTaskMapper.selectList(any())).thenReturn(List.of(his));

        assertFalse(checker.isParticipant(INSTANCE_ID, USER_1));
    }

    @Test
    void blankInputShouldNotBeParticipant() {
        assertFalse(checker.isParticipant(null, USER_1));
        assertFalse(checker.isParticipant(INSTANCE_ID, null));
        assertFalse(checker.isParticipant(INSTANCE_ID, " "));
        verifyNoInteractions(flowTaskMapper, flowHisTaskMapper, flowUserService);
    }

    @Test
    void emptyTaskAndHistoryShouldNotBeParticipant() {
        when(flowTaskMapper.selectList(any())).thenReturn(List.of());
        when(flowHisTaskMapper.selectList(any())).thenReturn(List.of());

        assertFalse(checker.isParticipant(INSTANCE_ID, USER_1));
    }
}
