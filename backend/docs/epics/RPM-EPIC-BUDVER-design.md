# RPM-EPIC-BUDVER：预算版本流 — 设计说明



**Epic ID**：RPM-EPIC-BUDVER  

**状态**：M3 已交付（M1 状态机 + M2 前端按钮 + M3 人事占位）  

**对齐**：概要设计「变更：预算」→ 预算变更走版本流；负责人与人事主数据对接留 M3



---



## 1. 背景



### 现状



- 表 `rpm_project_budget` 已有 `version_no`、`budget_status`（0 草稿 / 1 已提交 / 2 已锁定 / 3 已变更作废）。

- 前端可手填 `budgetStatus`，后端 CRUD **未强制**状态机；明细增删改**未校验**主表是否锁定。

- 总览 `GET /overview/{projectId}` 已优先取**已锁定**版本，否则最新版。



### 缺口



1. 正式状态流转 API（提交 / 锁定 / 变更修订）。

2. 草稿可写、非草稿只读的统一守卫。

3. 「从锁定版复制出新草稿」的变更修订流程。

4. 人事主数据对接（非 M1）。



---



## 2. MVP 目标（M1~M2）



| 里程碑 | 内容 |

|--------|------|

| **M1** | 后端状态机 + 守卫 + 单测 + 冒烟 |

| **M2** | 项目预算页操作按钮（提交/锁定/变更修订）+ i18n + 错误码 |

| **M3** | 负责人同步 / 人事主数据占位（后续） | **done** |



### 状态流转



```

[0 草稿] --submit--> [1 已提交] --lock--> [2 已锁定]

                                              |

                                         revise（复制明细）

                                              v

                                    [3 已作废] + [0 新草稿 vN+1]

```



### 规则



1. **仅草稿（0）**可改主表元数据、增删改明细、删除版本。

2. **提交（0→1）**：至少 1 条预算明细。

3. **锁定（1→2）**：写入 `lock_time`；同步项目 `leader_user_id` 到预算主表冗余字段。

4. **变更修订**：源版本须为 **2**；同项目不能已有草稿；复制明细到新版本；源版本改 **3**。

5. **新建版本**：仍走 `POST /rpm/project/budget`（自动 `version_no+1`、状态 0）；若已有草稿则拒绝。



### 非目标



- Warm-Flow 审批流挂接（可后续 Epic 扩展）。

- 人事系统实时同步（M3 占位）。



---



## 3. API（M1）



| 方法 | 路径 | 权限 | 说明 |

|------|------|------|------|

| POST | `/rpm/project/budget/{budgetId}/submit` | `rpm:budget:edit` | 0→1 |

| POST | `/rpm/project/budget/{budgetId}/lock` | `rpm:budget:edit` | 1→2 |

| POST | `/rpm/project/budget/{budgetId}/revise` | `rpm:budget:edit` | 2→复制为新草稿，旧版→3 |



### 错误码（520240~520249）



| 码 | 含义 |

|----|------|

| 520240 | 仅草稿可编辑 |

| 520241 | 状态流转非法 |

| 520242 | 提交须至少一条明细 |

| 520243 | 仅已锁定版本可变更修订 |

| 520244 | 该项目已有草稿版本 |

| 520245 | 非草稿版本不可删除 |



---



## 4. 测试



- 单测：`RpmBudgetVersionLifecycleTest`（Mock Mapper 或纯规则测试）。

- 冒烟：`rpm_inprogress_module_smoke.ps1 -IncludeBudgetVersionValidation`（490003 项目）。



---



**M1 交付**：状态机服务 + 守卫 + API + 单测 + 冒烟。

---

## 5. M3 人事主数据占位

1. **配置**：`rpm.hr.provider=LOCAL|EXTERNAL`；`rpm.hr.sync-on-lock=true`；`rpm.hr.external.*` 外部接口占位。
2. **提供者**：`RpmLocalHrMasterDataProvider`（回落系统用户）；`RpmExternalHrMasterDataProvider`（未配置 HTTP，可 fallbackToLocal）。
3. **API**：
   - `GET /rpm/project/budget/hrLeader/status?projectId=`
   - `POST /rpm/project/budget/hrLeader/sync?projectId=`
4. **锁定联动**：`lockVersion` 前可选自动 `syncLeaderFromHr`。
5. **前端**：项目预算页展示负责人对比 +「同步负责人」按钮。
6. **错误码**：520246 提供者不可用；520247 未解析到负责人。

**M3 交付**：占位提供者 + 同步 API + 前端 + 冒烟 `-IncludeBudgetHrSyncValidation`。

