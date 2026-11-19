package org.dromara.rpm.acceptance;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.spring.SaTokenContextForSpringInJakartaServlet;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.ibatis.session.SqlSessionFactory;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.domain.dto.UserDTO;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.json.config.JacksonConfig;
import org.dromara.common.satoken.core.service.SaPermissionImpl;
import org.dromara.common.satoken.handler.SaTokenExceptionHandler;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.handler.GlobalExceptionHandler;
import org.dromara.rpm.config.RpmWorkflowOutboxProperties;
import org.dromara.rpm.controller.*;
import org.dromara.rpm.handler.RpmProjectCorrectionWorkflowHandler;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.service.*;
import org.dromara.rpm.service.impl.*;
import org.dromara.rpm.service.support.*;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.core.entity.Node;
import org.dromara.warm.flow.core.entity.Skip;
import org.dromara.warm.flow.orm.entity.FlowDefinition;
import org.dromara.warm.flow.orm.entity.FlowNode;
import org.dromara.warm.flow.orm.entity.FlowSkip;
import org.dromara.warm.flow.spring.boot.config.FlowAutoConfig;
import org.dromara.workflow.common.FlowParticipantChecker;
import org.dromara.workflow.controller.FlwTaskController;
import org.dromara.workflow.handler.FlowProcessEventHandler;
import org.dromara.workflow.handler.WorkflowPermissionHandler;
import org.dromara.workflow.handler.WarmFlowDataFillHandler;
import org.dromara.workflow.handler.WarmFlowTenantHandler;
import org.dromara.workflow.listener.WorkflowGlobalListener;
import org.dromara.workflow.service.IFlwCommonService;
import org.dromara.workflow.service.IFlwTaskAssigneeService;
import org.dromara.workflow.service.impl.FlwTaskServiceImpl;
import org.dromara.workflow.service.impl.FlwInstanceServiceImpl;
import org.dromara.workflow.service.impl.WorkflowServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.embedded.undertow.UndertowServletWebServerFactory;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;

/**
 * Opt-in socket HTTP + real RPM services/MyBatis/transactions, using a fresh in-memory H2 only.
 * No application*.yml, auto-configuration, Redis, OSS or external datasource is loaded.
 * Off-path collaborators are explicit mocks; this is not production login/Redis acceptance.
 */
@EnabledIfSystemProperty(named = "rpm.continuous.h2", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RpmContinuousHttpH2Test {
    private ConfigurableApplicationContext context;
    private JdbcTemplate db;
    private ObjectMapper json;
    private String base;
    private String token;
    private final HttpClient http = HttpClient.newHttpClient();
    private final List<Map<String, Object>> exchanges = Collections.synchronizedList(new ArrayList<>());
    private static final long PROJECT = 910000000000000001L;
    private static final long OTHER = 910000000000000002L;

    @BeforeAll
    void start() throws Exception {
        SaManager.getConfig().setJwtSecretKey(UUID.randomUUID().toString() + UUID.randomUUID());
        StpUtil.setStpLogic(new StpLogicJwtForSimple());
        SaManager.setSaTokenContext(new SaTokenContextForSpringInJakartaServlet());
        SaManager.setStpInterface(new SaPermissionImpl());
        SpringApplication app = new SpringApplication(IsolatedConfig.class);
        // No production configuration files may be read, even when tests run from ruoyi-admin.
        context = app.run("--spring.config.name=rpm-continuous-h2-does-not-exist",
            "--server.address=127.0.0.1", "--server.port=0", "--tenant.enable=false",
            "--warm-flow.enabled=true", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        db = context.getBean(JdbcTemplate.class);
        json = context.getBean(ObjectMapper.class);
        createSchema();
        FlowEngine.initDataFillHandler(WarmFlowDataFillHandler.class.getName());
        FlowEngine.initTenantHandler(WarmFlowTenantHandler.class.getName());
        FlowEngine.initPermissionHandler(WorkflowPermissionHandler.class.getName());
        FlowEngine.initGlobalListener(WorkflowGlobalListener.class.getName());
        seed();
        seedWorkflow();
        token = call("POST", "/__fixture/login/owner", null).path("data").asText();
    }

    @AfterAll
    void stop() throws Exception {
        try {
            Path dir = Path.of(System.getProperty("rpm.continuous.evidence", "target/rpm-continuous-h2"));
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("http-exchanges.json"),
                json.writerWithDefaultPrettyPrinter().writeValueAsString(exchanges));
            if (db != null) {
                try (var connection = context.getBean(DataSource.class).getConnection()) {
                    Files.writeString(dir.resolve("scope.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(Map.of(
                        "database", connection.getMetaData().getURL(), "httpBase", base,
                        "realBusinessBeans", IsolatedConfig.REAL.stream().map(Class::getName).toList(),
                        "offPathFixtureBeans", Arrays.stream(context.getBeanDefinitionNames()).filter(n -> n.startsWith("offPath_")).sorted().toList(),
                        "boundaries", List.of("synthetic directory/login", "in-memory Sa-Token DAO", "notifications disabled",
                            "single H2 datasource, no cross-database acceptance", "entity-derived H2 schema, not MySQL migration acceptance"))));
                }
                Files.writeString(dir.resolve("database-final.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(Map.of(
                    "projects", db.queryForList("SELECT project_id,apply_status,project_status,flow_instance_id FROM rpm_project ORDER BY project_id"),
                    "corrections", db.queryForList("SELECT project_id,submit_round,correction_status,event_key FROM rpm_project_correction"),
                    "outbox", db.queryForList("SELECT project_id,flow_code,status,flow_instance_id,attempt_count FROM rpm_workflow_outbox ORDER BY outbox_id"),
                    "recordCount", count("rpm_project_period_record"), "personnelCount", count("rpm_project_period_personnel"),
                    "equipmentCount", count("rpm_project_period_equipment"), "milestoneCount", count("rpm_project_milestone"))));
            }
        } finally {
            if (context != null) context.close();
        }
    }

    private void createSchema() {
        // Derived from production entity metadata, not a copy of an existing business database.
        for (var table : TableInfoHelper.getTableInfos()) {
            List<String> columns = new ArrayList<>();
            if (table.getKeyColumn() != null) columns.add(table.getKeyColumn() + " BIGINT PRIMARY KEY");
            for (var field : table.getFieldList()) {
                Class<?> type = field.getPropertyType();
                String sqlType = type == Long.class || type == long.class ? "BIGINT"
                    : type == Integer.class || type == int.class ? "INT"
                    : type == BigDecimal.class ? "DECIMAL(22,4)"
                    : Date.class.isAssignableFrom(type) ? "TIMESTAMP(3)"
                    : type == Boolean.class || type == boolean.class ? "BOOLEAN" : "VARCHAR(1000000)";
                String defaultValue = field.isLogicDelete() ? " DEFAULT '0'" : "";
                columns.add(field.getColumn() + " " + sqlType + defaultValue);
            }
            db.execute("CREATE TABLE IF NOT EXISTS " + table.getTableName() + " (" + String.join(",", columns) + ")");
        }
        db.execute("CREATE UNIQUE INDEX correction_event ON rpm_project_correction(event_key)");
        db.execute("CREATE UNIQUE INDEX outbox_key ON rpm_workflow_outbox(idempotency_key)");
    }

    private void seed() {
        for (long id : List.of(PROJECT, OTHER)) {
            db.update("INSERT INTO rpm_project(project_id,tenant_id,project_name,project_no,project_kind,project_category,"
                + "project_status,apply_status,plan_start_date,plan_end_date,leader_user_id,applicant_user_id,create_by,"
                + "undertaking_dept_id,total_budget_amount) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, "000000", "虚构连续验收项目" + (id == PROJECT ? "甲" : "乙"), "FICTION-" + id,
                "STANDARD", "C", "PREPARING", "0", Timestamp.valueOf("2025-12-01 00:00:00"),
                Timestamp.valueOf("2026-01-31 00:00:00"), 9001L, 9001L, 9001L, 900L, new BigDecimal("1000"));
        }
        db.update("INSERT INTO rpm_apply_rule_category(id,rule_id,tenant_id,project_category) VALUES(1,1,'000000','C')");
        db.update("INSERT INTO rpm_apply_rule_stage(id,rule_id,tenant_id,apply_stage) VALUES(1,1,'000000','2')");
        db.update("INSERT INTO rpm_apply_rule(rule_id,tenant_id,rule_code,rule_name,project_category,apply_stage,"
            + "field_code,check_type,check_expr,error_message,status,sort_order) VALUES(1,'000000','TEST_NAME',"
            + "'虚构字段要求','C','2','research_summary','REQUIRED',NULL,'请填写研究内容','0',1)");
    }

    private void seedWorkflow() {
        for (String code : List.of("rpm_project_pre_apply", "rpm_project_approval")) {
            FlowDefinition def = new FlowDefinition();
            long definitionId = "rpm_project_pre_apply".equals(code) ? 801L : 802L;
            def.setId(definitionId);
            def.setFlowCode(code).setFlowName("虚构连续验收审批").setVersion("1").setCategory("fictional")
                .setFormCustom("Y").setFormPath("/rpm/apply/project").setActivityStatus(1).setIsPublish(0);
            List<Node> nodes = new ArrayList<>();
            String[] codes = {"start", "apply", "review", "end"};
            int[] types = {0, 1, 1, 2};
            for (int i = 0; i < codes.length; i++) {
                FlowNode node = new FlowNode();
                node.setId(definitionId * 10 + i).setDefinitionId(definitionId);
                node.setNodeCode(codes[i]).setNodeName("虚构" + codes[i]).setNodeType(types[i])
                    .setPermissionFlag(i == 2 ? "9003" : "9001").setNodeRatio("0");
                nodes.add(node);
            }
            List<Skip> skips = new ArrayList<>();
            for (int i = 0; i < codes.length - 1; i++) {
                FlowSkip skip = new FlowSkip();
                skip.setDefinitionId(definitionId).setNodeId(definitionId * 10 + i);
                skip.setNowNodeCode(codes[i]).setNextNodeCode(codes[i + 1])
                    .setNowNodeType(types[i]).setNextNodeType(types[i + 1]).setSkipType("PASS");
                skips.add(skip);
            }
            var saved = FlowEngine.defService().insertFlow(def, nodes, skips);
            assertTrue(FlowEngine.defService().publish(saved.getId()));
        }
    }

    @Test @Order(1)
    void preflightIsReadOnlyAndAggregatesMissingRequirements() throws Exception {
        long logCount = count("rpm_apply_validate_log");
        JsonNode response = ok(call("GET", "/rpm/project/applyCheck/" + PROJECT + "?stage=2", null));
        Set<String> rules = new HashSet<>();
        response.forEach(issue -> rules.add(issue.path("ruleCode").asText()));
        assertTrue(rules.containsAll(Set.of("PLAN_NOT_SELECTED", "TEST_NAME", "MATERIAL_APPLY_FORM",
            "MATERIAL_TASK_BOOK", "MATERIAL_IMPLEMENTATION_PLAN", "APPLY_STATUS")), response.toString());
        assertEquals(logCount, count("rpm_apply_validate_log"));
        assertEquals("0", db.queryForObject("SELECT apply_status FROM rpm_project WHERE project_id=?", String.class, PROJECT));
        assertEquals(0, count("rpm_workflow_outbox"));
        rejected(call("GET", "/rpm/project/applyCheck/" + PROJECT + "?stage=3", null), "申报阶段");
    }

    @Test @Order(2)
    void formalSubmitAndCorrectionAreTransactional() throws Exception {
        // Real validation, Outbox and project row update. No successful flow engine is faked here.
        rejected(call("PUT", "/rpm/project/submit/pre/" + PROJECT, null), "申报计划");
        assertEquals(0, count("rpm_workflow_outbox"));
        db.update("INSERT INTO rpm_apply_plan(plan_id,tenant_id,plan_name,plan_purpose,plan_year,plan_status,"
            + "apply_start_time,apply_end_time) VALUES(1,'000000','虚构验收计划',"
            + "'NEW_APPLY',2026,'1',TIMESTAMP '2020-01-01 00:00:00',TIMESTAMP '2030-01-01 00:00:00')");
        db.update("INSERT INTO rpm_project_apply(apply_id,tenant_id,project_id,plan_id,submit_count) VALUES(1,'000000',?,1,0)", PROJECT);
        ok(call("PUT", "/rpm/project/submit/pre/" + PROJECT, null));
        assertEquals(1, count("rpm_workflow_outbox"));
        assertEquals(1, db.queryForObject("SELECT submit_count FROM rpm_project_apply WHERE apply_id=1", Integer.class));
        JsonNode pending = ok(call("GET", "/rpm/project/applyCheck/" + PROJECT + "?stage=2", null));
        assertTrue(pending.toString().contains("PRE_APPLY_PENDING"));
        rejected(call("PUT", "/rpm/project/submit/formal/" + PROJECT, null), "预申报");
        ok(call("POST", "/__fixture/deliver", null));
        assertEquals("SUCCEEDED", db.queryForObject("SELECT status FROM rpm_workflow_outbox", String.class));
        Long firstPreInstance = db.queryForObject("SELECT flow_instance_id FROM rpm_project WHERE project_id=?", Long.class, PROJECT);
        String owner = token;
        token = call("POST", "/__fixture/login/reviewer", null).path("data").asText();
        JsonNode todos = call("GET", "/workflow/task/pageByTaskWait?pageNum=1&pageSize=10", null);
        assertEquals(1, todos.path("total").asInt(), todos.toPrettyString());
        String taskId = todos.path("rows").get(0).path("id").asText();
        ObjectNode back = json.createObjectNode().put("taskId", taskId).put("nodeCode", "apply").put("message", "虚构补正意见");
        back.putObject("variables").putArray("rpmCorrectionItems").addObject()
            .put("targetType", "FIELD").put("targetCode", "researchSummary").put("instruction", "补充虚构研究内容");
        ok(call("POST", "/workflow/task/backProcess", back));
        token = owner;
        JsonNode corrections = ok(call("GET", "/rpm/project/correction/" + PROJECT, null));
        assertEquals(1, corrections.size(), corrections.toPrettyString());
        assertEquals("OPEN", corrections.get(0).path("status").asText());
        rejected(call("PUT", "/rpm/project/submit/formal/" + PROJECT, null), "预申报");
        assertEquals("OPEN", ok(call("GET", "/rpm/project/correction/" + PROJECT, null)).get(0).path("status").asText());
        ok(call("PUT", "/rpm/project/submit/pre/" + PROJECT, null));
        assertEquals("RESUBMITTED", ok(call("GET", "/rpm/project/correction/" + PROJECT, null)).get(0).path("status").asText());
        ok(call("POST", "/__fixture/deliver", null));
        Long currentPreInstance = db.queryForObject("SELECT flow_instance_id FROM rpm_project WHERE project_id=?", Long.class, PROJECT);
        ObjectNode oldPre = json.createObjectNode().put("flowCode", "rpm_project_pre_apply")
            .put("businessId", PROJECT + ":rpm_project_pre_apply:0").put("instanceId", firstPreInstance.toString())
            .put("status", "finish").put("submit", false);
        ok(call("POST", "/__fixture/replay", oldPre));
        assertEquals(currentPreInstance, db.queryForObject("SELECT flow_instance_id FROM rpm_project WHERE project_id=?", Long.class, PROJECT));
        assertEquals("RESUBMITTED", ok(call("GET", "/rpm/project/correction/" + PROJECT, null)).get(0).path("status").asText());
        token = call("POST", "/__fixture/login/reviewer", null).path("data").asText();
        todos = call("GET", "/workflow/task/pageByTaskWait?pageNum=1&pageSize=10", null);
        ok(call("POST", "/workflow/task/completeTask", json.createObjectNode()
            .put("taskId", todos.path("rows").get(0).path("id").asText()).put("handler", "9003").put("message", "虚构审批通过")));
        token = owner;
        assertEquals("CLOSED", ok(call("GET", "/rpm/project/correction/" + PROJECT, null)).get(0).path("status").asText());
        // Complete the formal application using synthetic material metadata, no OSS access.
        db.update("UPDATE rpm_project SET research_summary='虚构研究内容',apply_attachment_oss_ids='99001' WHERE project_id=?", PROJECT);
        for (int i = 1; i <= 2; i++) {
            db.update("INSERT INTO rpm_project_doc_type(doc_type_id,tenant_id,type_code,type_name,status) VALUES(?,'000000',?,?,'0')",
                i, i == 1 ? "TASK_BOOK" : "IMPLEMENTATION_PLAN", "虚构材料" + i);
            db.update("INSERT INTO rpm_project_file(file_id,tenant_id,project_id,doc_type_id,oss_id) VALUES(?,'000000',?,?,?)", i, PROJECT, i, 99000 + i);
        }
        assertEquals(0, ok(call("GET", "/rpm/project/applyCheck/" + PROJECT + "?stage=2", null)).size());
        ok(call("PUT", "/rpm/project/submit/formal/" + PROJECT, null));
        ok(call("POST", "/__fixture/deliver", null));
        ObjectNode stale = json.createObjectNode().put("flowCode", "rpm_project_approval")
            .put("businessId", PROJECT + ":rpm_project_approval:0").put("instanceId", "800001")
            .put("status", "finish").put("submit", false);
        ok(call("POST", "/__fixture/replay", stale));
        assertEquals("APPROVING", db.queryForObject("SELECT project_status FROM rpm_project WHERE project_id=?", String.class, PROJECT));
        token = call("POST", "/__fixture/login/reviewer", null).path("data").asText();
        todos = call("GET", "/workflow/task/pageByTaskWait?pageNum=1&pageSize=10", null);
        ok(call("POST", "/workflow/task/completeTask", json.createObjectNode()
            .put("taskId", todos.path("rows").get(0).path("id").asText()).put("handler", "9003").put("message", "虚构立项通过")));
        token = owner;
        assertEquals("IN_PROGRESS", db.queryForObject("SELECT project_status FROM rpm_project WHERE project_id=?", String.class, PROJECT));
    }

    @Test @Order(3)
    void startupPreviewConfirmAndDuplicateConfirm() throws Exception {
        rejected(call("GET", "/rpm/project/startup/preview/" + OTHER, null), "在研");
        JsonNode preview = ok(call("GET", "/rpm/project/startup/preview/" + PROJECT, null));
        assertEquals(0, count("rpm_project_milestone"));
        ObjectNode confirm = json.createObjectNode().put("projectId", Long.toString(PROJECT));
        confirm.set("milestones", preview.path("milestones"));
        assertEquals(3, ok(call("POST", "/rpm/project/startup/confirm", confirm)).asInt());
        assertEquals(0, ok(call("POST", "/rpm/project/startup/confirm", confirm)).asInt());
        assertEquals(3, count("rpm_project_milestone"));
        String ownerToken = token;
        token = call("POST", "/__fixture/login/outsider", null).path("data").asText();
        rejected(call("POST", "/rpm/project/startup/confirm", confirm), "项目不存在");
        token = ownerToken;
    }

    @Test @Order(4)
    void crossYearReportReadOnlyPreviewSaveSourcesAndReuse() throws Exception {
        for (String month : List.of("2025-11", "2025-12", "2026-01", "2026-02")) {
            ObjectNode monthly = json.createObjectNode().put("projectId", Long.toString(PROJECT))
                .put("recordMode", "MONTHLY").put("bizYearMonth", month).put("progressSummary", "虚构月报" + month);
            if ("2026-01".equals(month)) {
                monthly.putArray("personnelLines").addObject().put("personName", "虚构上期人员")
                    .put("roleTitle", "历史职称快照").put("workHours", 12).put("workContent", "上期工作");
                monthly.putArray("equipmentLines").addObject().put("equipmentName", "虚构上期设备")
                    .put("usageHours", 5).put("usageDesc", "上期使用");
            }
            ok(call("POST", "/rpm/project/periodRecord/saveDraft", monthly));
        }
        JsonNode reused = ok(call("GET", "/rpm/project/periodRecord/reusePrevious?projectId=" + PROJECT + "&bizYearMonth=2026-02", null));
        assertEquals("虚构上期人员", reused.path("personnelLines").get(0).path("personName").asText());
        assertEquals("历史职称快照", reused.path("personnelLines").get(0).path("roleTitle").asText());
        assertTrue(reused.path("personnelLines").get(0).path("workHours").isNull());
        assertTrue(reused.path("personnelLines").get(0).path("workContent").isNull());
        assertEquals("虚构上期设备", reused.path("equipmentLines").get(0).path("equipmentName").asText());
        assertTrue(reused.path("equipmentLines").get(0).path("usageHours").isNull());
        assertTrue(reused.path("equipmentLines").get(0).path("usageDesc").isNull());
        db.update("UPDATE rpm_project SET project_status='IN_PROGRESS' WHERE project_id=?", OTHER);
        ok(call("POST", "/rpm/project/periodRecord/saveDraft", json.createObjectNode()
            .put("projectId", Long.toString(OTHER)).put("recordMode", "MONTHLY")
            .put("bizYearMonth", "2025-12").put("progressSummary", "乙项目隔离内容")));
        db.update("INSERT INTO rpm_budget_execution(execution_id,project_id,occur_date,amount) VALUES(1,?,TIMESTAMP '2025-12-01 00:00:00',10)", PROJECT);
        db.update("INSERT INTO rpm_budget_execution(execution_id,project_id,occur_date,amount) VALUES(2,?,TIMESTAMP '2026-01-31 23:59:59.999',20)", PROJECT);
        db.update("INSERT INTO rpm_budget_execution(execution_id,project_id,occur_date,amount) VALUES(3,?,TIMESTAMP '2026-02-01 00:00:00',900)", PROJECT);
        db.update("INSERT INTO rpm_budget_execution(execution_id,project_id,occur_date,amount) VALUES(4,?,TIMESTAMP '2025-12-01 00:00:00',800)", OTHER);
        db.update("INSERT INTO rpm_achievement(achievement_id,project_id,achv_title,publish_date) VALUES(1,?,'虚构期内成果',TIMESTAMP '2026-01-31 23:59:59.999')", PROJECT);
        db.update("INSERT INTO rpm_achievement(achievement_id,project_id,achv_title,publish_date) VALUES(2,?,'乙项目成果',TIMESTAMP '2025-12-01 00:00:00')", OTHER);
        db.update("UPDATE rpm_project_milestone SET milestone_status='2',actual_date=TIMESTAMP '2025-12-01 00:00:00' WHERE project_id=? AND remark='STARTUP:OPENING'", PROJECT);
        ObjectNode request = json.createObjectNode().put("projectId", Long.toString(PROJECT))
            .put("phaseName", "虚构跨年中期").put("reportFrom", "2025-12").put("reportTo", "2026-01");
        long before = count("rpm_project_period_record");
        ObjectNode draft = (ObjectNode) ok(call("POST", "/rpm/project/periodRecord/previewReport", request));
        assertEquals(before, count("rpm_project_period_record"));
        String progress = draft.path("progressSummary").asText();
        assertTrue(progress.contains("虚构月报2025-12") && progress.contains("虚构月报2026-01"));
        assertFalse(progress.contains("虚构月报2025-11") || progress.contains("虚构月报2026-02") || progress.contains("乙项目隔离内容"));
        JsonNode sources = json.readTree(draft.path("sourceSnapshot").asText());
        assertEquals(2, sources.path("monthlyRecords").size());
        assertEquals(2, sources.path("budgetExecutions").size());
        assertEquals(0, new BigDecimal("30").compareTo(new BigDecimal(sources.path("executionAmount").asText())));
        assertEquals(1, sources.path("achievements").size());
        assertEquals(1, sources.path("milestones").size());
        ObjectNode forged = draft.deepCopy().put("sourceSnapshot", "{}");
        rejected(call("POST", "/rpm/project/periodRecord/saveDraft", forged), "来源");
        assertEquals(before, count("rpm_project_period_record"));
        draft.putArray("personnelLines").addObject().put("personName", "虚构研究员甲").put("roleTitle", "测试职称")
            .put("workHours", 8).put("workContent", "当期虚构工作");
        draft.putArray("equipmentLines").addObject().put("equipmentName", "虚构设备甲").put("usageHours", 2).put("usageDesc", "当期虚构使用");
        String recordId = ok(call("POST", "/rpm/project/periodRecord/saveDraft", draft)).asText();
        assertEquals(before + 1, count("rpm_project_period_record"));
        JsonNode saved = ok(call("GET", "/rpm/project/periodRecord/" + recordId, null));
        assertEquals(1, saved.path("personnelLines").size());
        assertEquals(1, saved.path("equipmentLines").size());
        String snapshot = saved.path("sourceSnapshot").asText();
        db.update("UPDATE rpm_project_period_record SET progress_summary='源台账已变' WHERE project_id=? AND biz_year_month='2025-12'", PROJECT);
        draft.put("recordId", recordId).put("sourceSnapshot", snapshot).put("progressSummary", "编辑确认正文");
        ok(call("POST", "/rpm/project/periodRecord/saveDraft", draft));
        assertEquals(snapshot, ok(call("GET", "/rpm/project/periodRecord/" + recordId, null)).path("sourceSnapshot").asText());
        rejected(call("POST", "/rpm/project/periodRecord/saveDraft", draft.deepCopy().put("reportFrom", "2025-11")), "来源");
    }

    @Test @Order(5)
    void oldWorkflowEventCannotReopenAnApprovedProject() throws Exception {
        long corrections = count("rpm_project_correction");
        long audit = count("rpm_project_status_log");
        ObjectNode event = json.createObjectNode().put("flowCode", "rpm_project_approval")
            .put("businessId", PROJECT + ":rpm_project_approval:0").put("instanceId", "800001")
            .put("status", "back").put("submit", false);
        event.putObject("params").put("message", "虚构旧轮次重放").put("taskId", "800002");
        ok(call("POST", "/__fixture/replay", event));
        assertEquals("IN_PROGRESS", db.queryForObject("SELECT project_status FROM rpm_project WHERE project_id=?", String.class, PROJECT));
        assertEquals(corrections, count("rpm_project_correction"));
        assertEquals(audit, count("rpm_project_status_log"));
    }

    @Test @Order(6)
    void detailSqlFailureRollsBackHeaderAndAllLines() throws Exception {
        long records = count("rpm_project_period_record");
        long people = count("rpm_project_period_personnel");
        long equipment = count("rpm_project_period_equipment");
        db.execute("ALTER TABLE rpm_project_period_equipment ADD CONSTRAINT fixture_equipment_failure CHECK (equipment_name <> '虚构故障设备')");
        try {
            ObjectNode draft = json.createObjectNode().put("projectId", Long.toString(PROJECT))
                .put("recordMode", "MONTHLY").put("bizYearMonth", "2026-03").put("progressSummary", "虚构事务回滚");
            draft.putArray("personnelLines").addObject().put("personName", "虚构应回滚人员").put("workHours", 3);
            draft.putArray("equipmentLines").addObject().put("equipmentName", "虚构故障设备").put("usageHours", 3);
            assertNotEquals(200, call("POST", "/rpm/project/periodRecord/saveDraft", draft).path("code").asInt());
            assertEquals(records, count("rpm_project_period_record"));
            assertEquals(people, count("rpm_project_period_personnel"));
            assertEquals(equipment, count("rpm_project_period_equipment"));
        } finally {
            db.execute("ALTER TABLE rpm_project_period_equipment DROP CONSTRAINT fixture_equipment_failure");
        }
    }

    @Test @Order(7)
    void authenticationAndWritePermissionAreEnforced() throws Exception {
        String owner = token;
        try {
            token = null;
            assertEquals(401, call("GET", "/rpm/project/startup/preview/" + PROJECT, null).path("code").asInt());
            token = call("POST", "/__fixture/login/reader", null).path("data").asText();
            assertEquals(403, call("POST", "/rpm/project/periodRecord/saveDraft", json.createObjectNode()
                .put("projectId", Long.toString(PROJECT)).put("recordMode", "MONTHLY").put("bizYearMonth", "2026-04")).path("code").asInt());
        } finally { token = owner; }
    }

    @Test @Order(8)
    void startupInvalidSecondItemRollsBackAndConcurrentConfirmCreatesOneSet() throws Exception {
        ObjectNode request = json.createObjectNode().put("projectId", Long.toString(OTHER));
        JsonNode plan = ok(call("GET", "/rpm/project/startup/preview/" + OTHER, null));
        request.set("milestones", plan.path("milestones"));
        ObjectNode malformed = request.deepCopy();
        ((ObjectNode) malformed.path("milestones").get(1)).put("taskKey", "UNKNOWN");
        long before = count("rpm_project_milestone");
        rejected(call("POST", "/rpm/project/startup/confirm", malformed), "不支持的启动任务类型");
        assertEquals(before, count("rpm_project_milestone"));
        java.util.function.Supplier<JsonNode> confirm = () -> {
            try { return call("POST", "/rpm/project/startup/confirm", request); }
            catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
        };
        var first = java.util.concurrent.CompletableFuture.supplyAsync(confirm);
        var second = java.util.concurrent.CompletableFuture.supplyAsync(confirm);
        assertEquals(3, ok(first.get()).asInt() + ok(second.get()).asInt());
        assertEquals(before + 3, count("rpm_project_milestone"));
    }

    @Test @Order(9)
    void manualApprovalCorrectionRetainsRoundScopeAndHistoricalSnapshot() throws Exception {
        long id = PROJECT + 2;
        db.update("INSERT INTO rpm_project(project_id,tenant_id,project_name,project_no,project_kind,project_category,"
            + "project_status,apply_status,leader_user_id,applicant_user_id,create_by) VALUES(?,'000000','虚构手工补正项目',"
            + "'FICTION-MANUAL','STANDARD','C','APPROVING','2',9001,9001,9001)", id);
        db.update("INSERT INTO rpm_project_apply(apply_id,tenant_id,project_id,plan_id,submit_count) VALUES(2,'000000',?,1,4)", id);
        db.update("INSERT INTO rpm_project_member(member_id,tenant_id,project_id,member_name,member_title,sort_order) VALUES(1,'000000',?,'历史虚构成员','历史虚构职称',1)", id);
        db.update("INSERT INTO rpm_project_budget(budget_id,tenant_id,project_id,budget_name,version_no,total_amount) VALUES(1,'000000',?,?,1,123)",
            id, RpmProjectApplyBudgetServiceImpl.APPLY_BUDGET_NAME);
        db.update("INSERT INTO rpm_project_budget(budget_id,tenant_id,project_id,budget_name,version_no,total_amount) VALUES(2,'000000',?,'执行预算',99,999)", id);
        String owner = token;
        token = call("POST", "/__fixture/login/admin", null).path("data").asText();
        try {
            ObjectNode reject = json.createObjectNode().put("projectId", Long.toString(id)).put("approveResult", "REJECT")
                .put("unitOpinion", "虚构手工审批意见");
            var items = reject.putArray("correctionItems");
            items.addObject().put("targetType", "FIELD").put("targetCode", "researchSummary").put("instruction", "补充虚构研究摘要");
            items.addObject().put("targetType", "MATERIAL").put("targetCode", "TASK_BOOK").put("instruction", "补充虚构任务书");
            ok(call("PUT", "/rpm/approval/manage/approve", reject));
            JsonNode row = ok(call("GET", "/rpm/project/correction/" + id, null)).get(0);
            assertEquals(4, row.path("submitRound").asInt());
            assertEquals(2, row.path("items").size());
            assertEquals("FORMAL_APPLY", row.path("applyStage").asText());
            assertEquals("OPEN", row.path("status").asText());
            String snapshot = row.path("projectSnapshotJson").asText();
            JsonNode frozen = json.readTree(snapshot);
            assertEquals("历史虚构职称", frozen.path("members").get(0).path("memberTitle").asText());
            assertEquals(0, new BigDecimal("123").compareTo(new BigDecimal(frozen.path("applyBudget").path("totalAmount").asText())));
            db.update("UPDATE rpm_project_member SET member_title='新职称' WHERE project_id=?", id);
            assertEquals(snapshot, ok(call("GET", "/rpm/project/correction/" + id, null)).get(0).path("projectSnapshotJson").asText());
            ok(call("PUT", "/rpm/approval/manage/approve", json.createObjectNode().put("projectId", Long.toString(id))
                .put("approveResult", "PASS").put("unitOpinion", "虚构补正通过")));
            assertEquals("CLOSED", ok(call("GET", "/rpm/project/correction/" + id, null)).get(0).path("status").asText());
        } finally { token = owner; }
    }

    @Test @Order(10)
    void deletingOwnedProjectHidesRelatedRowsAndUpdatesDashboard() throws Exception {
        String owner = call("POST", "/__fixture/login/owner", null).path("data").asText();
        token = owner;
        long removedProject = PROJECT + 3;
        long survivingProject = PROJECT + 4;
        for (long id : List.of(removedProject, survivingProject)) {
            db.update("INSERT INTO rpm_project(project_id,tenant_id,project_name,project_no,project_kind,project_category,"
                + "project_status,apply_status,leader_user_id,applicant_user_id,create_by) "
                + "VALUES(?,'000000','虚构删除联调项目',?,'STANDARD','C','IN_PROGRESS','2',9001,9001,9001)", id, "FICTION-" + id);
            db.update("INSERT INTO rpm_achievement(achievement_id,tenant_id,project_id,achv_title,is_published) "
                + "VALUES(?,'000000',?,'虚构已发布成果','1')", id, id);
            db.update("INSERT INTO rpm_project_change(change_id,tenant_id,project_id,change_title) "
                + "VALUES(?,'000000',?,'虚构项目变更')", id, id);
            db.update("INSERT INTO rpm_project_closure(closure_id,tenant_id,project_id,closure_summary) "
                + "VALUES(?,'000000',?,'虚构结题依据')", id, id);
            db.update("INSERT INTO rpm_budget_execution(execution_id,tenant_id,project_id,amount) "
                + "VALUES(?,'000000',?,97.25)", id, id);
        }
        String summaryUrl = "/rpm/project/dashboard/summary";
        String publishedUrl = "/rpm/project/achievement/published/list?pageNum=1&pageSize=100";
        String changesUrl = "/rpm/project/changeRequest/list?pageNum=1&pageSize=100";
        String closureUrl = "/rpm/project/closure/" + removedProject;
        assertTrue(ok(call("GET", "/rpm/project/" + removedProject, null)).path("deletable").asBoolean());
        assertEquals("虚构结题依据", ok(call("GET", closureUrl, null)).path("closureSummary").asText());
        JsonNode beforeSummary = ok(call("GET", summaryUrl, null));
        assertIdInPage(publishedUrl, "projectId", removedProject, true);
        assertIdInPage(changesUrl, "projectId", removedProject, true);

        token = call("POST", "/__fixture/login/reviewer", null).path("data").asText();
        assertFalse(ok(call("GET", "/rpm/project/" + removedProject, null)).path("deletable").asBoolean());
        rejected(call("DELETE", "/rpm/project/" + removedProject, null), "无权删除");
        assertIdInPage(publishedUrl, "projectId", removedProject, true);
        token = owner;
        ok(call("DELETE", "/rpm/project/" + removedProject, null));

        assertEquals("1", db.queryForObject("SELECT del_flag FROM rpm_project WHERE project_id=?", String.class, removedProject));
        JsonNode removedDetail = ok(call("GET", "/rpm/project/" + removedProject, null));
        assertTrue(removedDetail.isMissingNode() || removedDetail.isNull(), removedDetail.toPrettyString());
        assertFalse(ok(call("GET", closureUrl, null)).hasNonNull("closureSummary"));
        for (String url : List.of(publishedUrl, changesUrl)) {
            assertIdInPage(url, "projectId", removedProject, false);
            assertIdInPage(url, "projectId", survivingProject, true);
        }
        JsonNode afterSummary = ok(call("GET", summaryUrl, null));
        assertEquals(beforeSummary.path("totalProjectCount").asLong() - 1, afterSummary.path("totalProjectCount").asLong());
        assertEquals(beforeSummary.path("achievementCount").asLong() - 1, afterSummary.path("achievementCount").asLong());
        assertEquals(0, new BigDecimal("97.25").compareTo(
            new BigDecimal(beforeSummary.path("budgetExecutionTotalAmount").asText())
                .subtract(new BigDecimal(afterSummary.path("budgetExecutionTotalAmount").asText()))));
        assertEquals("0", db.queryForObject("SELECT del_flag FROM rpm_achievement WHERE achievement_id=?", String.class, removedProject));
        assertEquals("0", db.queryForObject("SELECT del_flag FROM rpm_budget_execution WHERE execution_id=?", String.class, removedProject));
    }

    @Test @Order(11)
    void deletingProjectWithActiveReviewClosesTaskAndPreservesHistory() throws Exception {
        long projectId = PROJECT + 5;
        db.update("INSERT INTO rpm_project(project_id,tenant_id,project_name,project_no,project_kind,project_category,"
            + "project_status,apply_status,plan_start_date,plan_end_date,leader_user_id,applicant_user_id,create_by,"
            + "undertaking_dept_id,total_budget_amount) VALUES(?,'000000','虚构待办删除项目','FICTION-DELETE-FLOW',"
            + "'STANDARD','C','PREPARING','0',TIMESTAMP '2025-12-01 00:00:00',TIMESTAMP '2026-01-31 00:00:00',9001,9001,9001,900,1000)",
            projectId);
        db.update("INSERT INTO rpm_apply_plan(plan_id,tenant_id,plan_name,plan_purpose,plan_year,plan_status,"
            + "apply_start_time,apply_end_time) VALUES(101,'000000','虚构待办删除计划','NEW_APPLY',2026,"
            + "'1',TIMESTAMP '2020-01-01 00:00:00',TIMESTAMP '2030-01-01 00:00:00')");
        db.update("INSERT INTO rpm_project_apply(apply_id,tenant_id,project_id,plan_id,submit_count) "
            + "VALUES(101,'000000',?,101,0)", projectId);
        String owner = call("POST", "/__fixture/login/owner", null).path("data").asText();
        token = owner;
        ok(call("PUT", "/rpm/project/submit/pre/" + projectId, null));
        ok(call("POST", "/__fixture/deliver", null));
        Long instanceId = db.queryForObject("SELECT flow_instance_id FROM rpm_project WHERE project_id=?", Long.class, projectId);
        assertNotNull(instanceId);
        Long taskId = db.queryForObject("SELECT id FROM flow_task WHERE instance_id=? AND del_flag='0'", Long.class, instanceId);
        List<Long> originalHistory = db.queryForList("SELECT id FROM flow_his_task WHERE instance_id=?", Long.class, instanceId);
        assertFalse(originalHistory.isEmpty());
        String reviewer = call("POST", "/__fixture/login/reviewer", null).path("data").asText();
        String todosUrl = "/workflow/task/pageByTaskWait?pageNum=1&pageSize=100";
        token = reviewer;
        assertIdInPage(todosUrl, "id", taskId, true);

        token = owner;
        RpmWorkflowOutboxProperties properties = context.getBean(RpmWorkflowOutboxProperties.class);
        properties.setEnabled(true);
        try {
            ok(call("DELETE", "/rpm/project/" + projectId, null));
        } finally {
            properties.setEnabled(false);
        }

        assertEquals("SUCCEEDED", db.queryForObject("SELECT status FROM rpm_workflow_outbox "
            + "WHERE project_id=? AND entity_type='PROJECT_DELETE'", String.class, projectId));
        assertEquals(BusinessStatusEnum.TERMINATION.getStatus(), db.queryForObject(
            "SELECT flow_status FROM flow_instance WHERE id=? AND del_flag='0'", String.class, instanceId));
        assertEquals(0L, db.queryForObject("SELECT count(*) FROM flow_task WHERE instance_id=? AND del_flag='0'", Long.class, instanceId));
        assertTrue(db.queryForList("SELECT id FROM flow_his_task WHERE instance_id=?", Long.class, instanceId)
            .containsAll(originalHistory));
        assertEquals("0", db.queryForObject("SELECT del_flag FROM rpm_project_apply WHERE project_id=?", String.class, projectId));
        token = reviewer;
        assertIdInPage(todosUrl, "id", taskId, false);
    }

    private void assertIdInPage(String path, String key, long id, boolean expected) throws Exception {
        JsonNode response = call("GET", path, null);
        assertEquals(200, response.path("code").asInt(), response.toPrettyString());
        assertTrue(response.path("rows").isArray(), response.toPrettyString());
        boolean found = false;
        for (JsonNode row : response.path("rows")) {
            if (row.path(key).asLong() == id) {
                found = true;
                break;
            }
        }
        assertEquals(expected, found, response.toPrettyString());
    }

    private long count(String table) {
        return db.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    private JsonNode call(String method, String path, JsonNode body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).timeout(java.time.Duration.ofSeconds(20))
            .header("Content-Type", "application/json");
        if (token != null) request.header("satoken", token);
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode result = json.readTree(response.body());
        if (!path.startsWith("/__fixture/login")) {
            exchanges.add(Map.of("method", method, "path", path, "httpStatus", response.statusCode(), "request",
                body == null ? json.nullNode() : body.deepCopy(), "response", result));
        }
        return result;
    }

    private JsonNode ok(JsonNode response) {
        assertEquals(200, response.path("code").asInt(), response.toPrettyString());
        return response.path("data");
    }

    private void rejected(JsonNode response, String messageFragment) {
        assertNotEquals(200, response.path("code").asInt(), response.toPrettyString());
        assertTrue(response.path("msg").asText().contains(messageFragment), response.toPrettyString());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableTransactionManagement(proxyTargetClass = true)
    @ComponentScan(basePackages = "org.dromara.rpm.domain", useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = io.github.linpeilie.BaseMapper.class))
    @MapperScan({"org.dromara.rpm.mapper", "org.dromara.workflow.mapper"})
    @Import({SpringUtils.class, GlobalExceptionHandler.class, SaTokenExceptionHandler.class,
        RpmProjectApplyCheckController.class, RpmProjectController.class, RpmProjectStartupController.class,
        RpmProjectPeriodRecordController.class, RpmProjectCorrectionController.class, RpmApprovalManageController.class, FixtureLogin.class,
        RpmAchievementController.class, RpmProjectChangeController.class, RpmProjectClosureController.class,
        FlowAutoConfig.class, org.dromara.warm.plugin.modes.sb.utils.SpringUtil.class, FlwTaskController.class})
    static class IsolatedConfig implements WebMvcConfigurer {
        private static final List<Class<?>> REAL = List.of(RpmProjectServiceImpl.class,
            RpmApplyValidationServiceImpl.class, RpmProjectCorrectionServiceImpl.class,
            RpmProjectCorrectionWorkflowHandler.class, RpmProjectPreApplyWorkflowHandler.class,
            RpmProjectStartupService.class, RpmProjectMilestoneServiceImpl.class,
            RpmProjectPeriodRecordServiceImpl.class, RpmProjectWorkflowCoordinatorImpl.class,
            RpmProjectWorkflowDeletion.class, RpmProjectDashboardServiceImpl.class, RpmAchievementServiceImpl.class,
            RpmProjectChangeServiceImpl.class, RpmProjectClosureServiceImpl.class,
            RpmWorkflowOutboxPublisher.class, RpmWorkflowVariableSupport.class, RpmApplyMaterialSupport.class,
            RpmProjectSpecialExtSupport.class, RpmSlaveTransactionHelper.class, RpmProjectStatusLogService.class,
            RpmWorkflowOutboxConsumer.class, RpmWorkflowMasterTransactionHelper.class, RpmWorkflowOutboxWriteBack.class,
            WorkflowServiceImpl.class, FlwTaskServiceImpl.class, FlwInstanceServiceImpl.class,
            FlowParticipantChecker.class, WorkflowGlobalListener.class, FlowProcessEventHandler.class,
            WorkflowPermissionHandler.class, RpmApprovalManageServiceImpl.class);

        @Bean static BeanFactoryPostProcessor businessBeans() {
            return factory -> {
                BeanDefinitionRegistry registry = (BeanDefinitionRegistry) factory;
                for (Class<?> type : REAL) registry.registerBeanDefinition(type.getSimpleName(), new RootBeanDefinition(type));
                Set<Class<?>> dependencies = new LinkedHashSet<>();
                List<Class<?>> consumers = new ArrayList<>(REAL);
                consumers.add(RpmProjectController.class);
                consumers.add(RpmApprovalManageController.class);
                for (Class<?> consumer : consumers) {
                    var constructor = Arrays.stream(consumer.getConstructors()).max(Comparator.comparingInt(c -> c.getParameterCount())).orElseThrow();
                    for (Class<?> dep : constructor.getParameterTypes()) {
                        if (REAL.stream().anyMatch(dep::isAssignableFrom) || dep.getPackageName().endsWith(".mapper")
                            || dep.getPackageName().startsWith("org.dromara.warm.flow.core.service")
                            || dep == ObjectMapper.class || dep == org.springframework.beans.factory.ObjectProvider.class) continue;
                        dependencies.add(dep);
                    }
                }
                for (Class<?> type : dependencies) {
                    if (type == RpmWorkflowOutboxProperties.class) continue;
                    RootBeanDefinition bean = new RootBeanDefinition(type);
                    bean.setInstanceSupplier(() -> {
                        Object instance = mock(type);
                        if (instance instanceof RpmWorkflowOutboxDispatcher dispatcher) {
                            doAnswer(invocation -> {
                                factory.getBean(RpmWorkflowOutboxConsumer.class).processById(invocation.getArgument(0));
                                return null;
                            }).when(dispatcher).processDeletionAfterCommit(anyLong());
                        }
                        if (instance instanceof IFlwCommonService common) when(common.applyNodeCode(anyLong())).thenReturn("apply");
                        if (instance instanceof org.dromara.common.core.service.UserService users) {
                            when(users.selectListByIds(anyList())).thenAnswer(invocation -> {
                                List<Long> ids = invocation.getArgument(0);
                                return ids.stream().map(id -> {
                                    UserDTO dto = new UserDTO();
                                    dto.setUserId(id);
                                    dto.setUserName("fictional-" + id);
                                    return dto;
                                }).toList();
                            });
                        }
                        if (instance instanceof IFlwTaskAssigneeService assignees) {
                            when(assignees.fetchUsersByStorageIds(anyString())).thenAnswer(invocation ->
                                Arrays.stream(invocation.<String>getArgument(0).split(",")).map(value -> {
                                    UserDTO dto = new UserDTO();
                                    dto.setUserId(Long.valueOf(value));
                                    dto.setUserName("fictional-" + value);
                                    return dto;
                                }).toList());
                        }
                        return instance;
                    });
                    registry.registerBeanDefinition("offPath_" + type.getSimpleName(), bean);
                }
            };
        }

        @Bean RpmWorkflowOutboxProperties outboxProperties() {
            RpmWorkflowOutboxProperties p = new RpmWorkflowOutboxProperties();
            p.setEnabled(false); // Exercise durable enqueue; explicit delivery is a separate assertion.
            return p;
        }
        @Bean ObjectMapper objectMapper() {
            return Jackson2ObjectMapperBuilder.json().modules(new JacksonConfig().registerJavaTimeModule()).build();
        }
        @Bean io.github.linpeilie.Converter converter(org.springframework.context.ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new io.github.linpeilie.mapstruct.SpringConverterFactory(applicationContext));
        }
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:rpm_continuous_" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE", "sa", UUID.randomUUID().toString());
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource ds) { return new JdbcTemplate(ds); }
        @Bean PlatformTransactionManager transactionManager(DataSource ds) { return new DataSourceTransactionManager(ds); }
        @Bean SqlSessionFactory sqlSessionFactory(DataSource ds) throws Exception {
            MybatisSqlSessionFactoryBean f = new MybatisSqlSessionFactoryBean();
            f.setDataSource(ds);
            MybatisConfiguration config = new MybatisConfiguration();
            config.setMapUnderscoreToCamelCase(true);
            f.setConfiguration(config);
            GlobalConfig global = new GlobalConfig();
            global.setDbConfig(new GlobalConfig.DbConfig().setLogicDeleteValue("1").setLogicNotDeleteValue("0"));
            f.setGlobalConfig(global);
            MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
            interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.H2));
            f.setPlugins(interceptor);
            List<org.springframework.core.io.Resource> resources = new ArrayList<>();
            var resolver = new PathMatchingResourcePatternResolver();
            resources.addAll(Arrays.asList(resolver.getResources("classpath*:mapper/rpm/*.xml")));
            resources.addAll(Arrays.asList(resolver.getResources("classpath*:mapper/workflow/*.xml")));
            f.setMapperLocations(resources.toArray(org.springframework.core.io.Resource[]::new));
            return f.getObject();
        }
        @Bean UndertowServletWebServerFactory webServerFactory() {
            UndertowServletWebServerFactory f = new UndertowServletWebServerFactory(0);
            f.setAddress(java.net.InetAddress.getLoopbackAddress());
            return f;
        }
        @Bean ServletRegistrationBean<DispatcherServlet> dispatcher(org.springframework.web.context.WebApplicationContext webContext) {
            return new ServletRegistrationBean<>(new DispatcherServlet(new org.springframework.web.context.support.GenericWebApplicationContext()), "/");
        }
        @Override public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new SaInterceptor(handle -> {
                if (!cn.dev33.satoken.context.SaHolder.getRequest().getRequestPath().startsWith("/__fixture/login")) StpUtil.checkLogin();
            })).addPathPatterns("/**");
        }
        @Override public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
            converters.add(new MappingJackson2HttpMessageConverter(objectMapper()));
        }
    }

    @RestController
    static class FixtureLogin {
        private final RpmWorkflowOutboxConsumer consumer;
        private final RpmWorkflowOutboxProperties properties;
        private final org.springframework.context.ApplicationEventPublisher events;
        FixtureLogin(RpmWorkflowOutboxConsumer consumer, RpmWorkflowOutboxProperties properties,
                     org.springframework.context.ApplicationEventPublisher events) {
            this.consumer = consumer;
            this.properties = properties;
            this.events = events;
        }
        @PostMapping("/__fixture/replay")
        public Map<String, Object> replay(@RequestBody ProcessEvent event) {
            events.publishEvent(event);
            return Map.of("code", 200);
        }
        @PostMapping("/__fixture/deliver")
        public Map<String, Object> deliver() {
            properties.setEnabled(true);
            try { return Map.of("code", 200, "data", consumer.processDue()); }
            finally { properties.setEnabled(false); }
        }
        @PostMapping("/__fixture/login/{role}")
        public Map<String, Object> login(@PathVariable String role) {
            LoginUser user = new LoginUser();
            user.setUserId("owner".equals(role) ? 9001L : "reviewer".equals(role) ? 9003L : "admin".equals(role) ? 9004L : 9002L);
            user.setTenantId("000000");
            user.setUsername("fictional-" + role);
            user.setUserType("sys_user");
            user.setDeptId(900L);
            user.setMenuPermission("reader".equals(role) ? Set.of("rpm:project:query") : Set.of("*:*:*"));
            user.setRolePermission(Set.of("admin".equals(role) ? "rpm_admin" : "rpm_specialist"));
            LoginHelper.login(user, null);
            return Map.of("code", 200, "data", StpUtil.getTokenValue());
        }
    }
}
