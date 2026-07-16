# RPM-EPIC-MTWF：多租户 × Warm-Flow — 设计说明



**Epic ID**：RPM-EPIC-MTWF  

**状态**：M1 已交付  

**对齐**：概要设计「多租户独立流程」→ 流程定义按租户发布与权限专项验证



---



## 1. 背景



- Warm-Flow 表（`flow_definition` / `flow_node` 等）含 `tenant_id`，种子脚本 `rpm_warm_flow_definitions_seed.sql` 默认写入租户 `000000`。

- 现有 `rpm_inspection_main.sql` 仅检查**全局**三条 `rpm_*` 流程是否发布，未按**活跃租户**逐项验收。

- RPM 起流依赖当前登录租户上下文；若某租户缺发布定义，业务会降级（无 `flow_instance_id`）。



## 2. MVP 目标（M1）



1. **SQL 巡检**：每个活跃租户（`sys_tenant.status=0`）均具备 3 条已发布 `rpm_*` 流程；节点 `tenant_id` 与定义一致。

2. **HTTP 冒烟**：登录指定租户后 `GET /workflow/definition/list` 可见 3 条 `rpm_*` 且 `tenantId` 与登录租户一致。

3. **编排**：纳入 `rpm_integration_acceptance.ps1`（`-IncludeMtwfValidation`）。



## 3. 非目标



- 自动为新建租户克隆流程定义（运维/套餐脚本另议）。

- 跨租户流程实例数据迁移。



## 4. 机读门禁（`rpm_inspection_mtwf_tenant_flow.sql`）



| gate | 含义 |

|------|------|

| `gate_mtwf_tenant_rpm_flows` | 每个活跃租户已发布 `rpm_*` 流程数 ≥ 3 |

| `gate_mtwf_node_tenant_match` | `flow_node.tenant_id` 与所属 `flow_definition.tenant_id` 一致 |



## 5. 冒烟脚本



`rpm_mtwf_tenant_flow_smoke.ps1`：执行 SQL 门禁 + HTTP 列表校验（默认租户 `000000`）。



---



**M1 交付**：设计 + SQL + 冒烟 + 联调编排挂钩。

