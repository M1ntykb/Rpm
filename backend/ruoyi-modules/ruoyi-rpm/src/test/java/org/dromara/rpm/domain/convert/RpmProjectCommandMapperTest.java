package org.dromara.rpm.domain.convert;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("dev")
class RpmProjectCommandMapperTest {

    private static final Set<String> SERVER_ONLY = Set.of(
        "applyStatus", "projectStatus", "flowInstanceId", "preApplyTime", "formalApplyTime",
        "approvePassTime", "version", "entrySource", "archiveConfirmTime", "archiveConfirmBy",
        "applicantUserId", "createBy", "createDept", "createTime", "updateBy", "updateTime",
        "projectNo"
    );

    @Test
    void saveBo_shouldNotDeclareServerOnlyFields() {
        Set<String> names = Arrays.stream(RpmProjectSaveBo.class.getDeclaredFields())
            .map(Field::getName)
            .collect(Collectors.toSet());
        for (String forbidden : SERVER_ONLY) {
            assertFalse(names.contains(forbidden), () -> "SaveBo must not expose " + forbidden);
        }
    }

    @Test
    void jackson_shouldIgnoreServerOnlyJsonAndMapperShouldNotCopyThem() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        RpmProjectSaveBo bo = mapper.readValue("""
            {
              "projectName": "白名单项目",
              "applyStatus": "2",
              "projectStatus": "ARCHIVED",
              "flowInstanceId": 99,
              "createBy": 1,
              "applicantUserId": 8,
              "entrySource": "HISTORICAL",
              "projectNo": "FAKE-001",
              "version": 7
            }
            """, RpmProjectSaveBo.class);
        assertEquals("白名单项目", bo.getProjectName());
        RpmProject entity = RpmProjectCommandMapper.toEntity(bo);
        assertEquals("白名单项目", entity.getProjectName());
        assertNull(entity.getApplyStatus());
        assertNull(entity.getProjectStatus());
        assertNull(entity.getFlowInstanceId());
        assertNull(entity.getCreateBy());
        assertNull(entity.getApplicantUserId());
        assertNull(entity.getEntrySource());
        assertNull(entity.getProjectNo());
        assertNull(entity.getVersion());
        assertNull(entity.getApprovePassTime());
        assertNull(entity.getArchiveConfirmBy());
    }
}
