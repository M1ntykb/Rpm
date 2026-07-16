# RPM-EPIC-TRACE-UI：流程时间线聚合 Warm-Flow — 设计说明

**Epic ID**：RPM-EPIC-TRACE-UI  
**状态**：M1 已交付  
**对齐**：项目流程与留痕页（`processTrace`）增强，将 Warm-Flow 历史/待办节点并入统一时间线

---

## 1. 背景

- 现有 `listProcessTrace` 仅合并 `rpm_project_status_log`（结构化履历）与 `rpm_project_approval`（预/正式申报审批留痕）。
- 项目、状态申请、变更、审批等业务表均可能持有 `flow_instance_id`，Warm-Flow 主库 `flow_his_task` / `flow_task` 含更细粒度的节点流转信息。
- 科研业务服务 `@DS("slave")`，流程表在主库，需独立 `@DS("master")` 支持类查询（模式同 `RpmWorkflowMasterTransactionHelper`）。

## 2. MVP 目标（M1）

1. **后端**：扩展 `traceType=WORKFLOW_TASK`，按项目收集关联 `flow_instance_id`，从主库拉取中间节点历史任务与待办任务，与现有留痕按 `occurTime` 降序合并。
2. **前端**：时间线新增「流程节点」标签与 i18n。
3. **兼容**：`warm-flow.enabled=false` 时跳过聚合（`ObjectProvider` 可选装配）。
4. **验证**：单测 + readonly 冒烟输出 trace 类型分布。

## 3. 非目标

- 流程图可视化、节点跳转、与审批管理页深度联动。
- 按 `business_id` 反查跨库映射（M1 仅用 RPM 从库已存的 `flow_instance_id`）。

## 4. 数据流

```
rpm_project / status_request / change / approval (slave)
    → 收集 flow_instance_id → instanceId → projectId
RpmProcessTraceWorkflowSupport (@DS master)
    → flow_his_task (BETWEEN) + flow_task (BETWEEN 待办)
    → RpmProjectProcessTraceVo (WORKFLOW_TASK)
listProcessTrace 与 STATUS_LOG / APPROVAL 合并排序
```

## 5. traceType 约定

| 值 | 含义 |
|----|------|
| `STATUS_LOG` | 结构化变更履历 |
| `APPROVAL` | 预/正式申报审批留痕 |
| `WORKFLOW_TASK` | Warm-Flow 节点（历史或待办） |

---

**M1 交付**：设计 + 后端聚合 + 前端展示 + 单测 + readonly 冒烟增强。

## 6. M2 增强（待办审批人 + 流程图跳转）

1. **待办审批人**：运行中 `flow_task` 经 `FlowEngine.userService().getByAssociateds` 解析首待办人 → `operatorUserId`（昵称翻译）；多人时 summary 标注待办人数。
2. **流程图跳转**：VO 增加 `flowInstanceId` / `workflowWaiting`；前端「查看流程图」弹窗嵌入 `flowChart` 组件。
3. **兼容**：userService 不可用时降级为「状态：待办」，不阻断留痕列表。

**M2 交付**：后端 enrichment + 前端弹窗 + i18n + 单测。
