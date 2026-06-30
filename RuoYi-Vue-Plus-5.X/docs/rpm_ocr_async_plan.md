# OCR 异步化实施计划（P1#4）

> 状态：**计划阶段，未实现**。2026-06-30 后端自查登记 P1#4，用户授权仅出计划不写代码。
> 关联：README「已知技术债」TD-005；自查报告 P1#4 / P2#7。
> 范围：`RpmProjectApplyFormParseServiceImpl#parseFromOss` 同步阻塞 HTTP 线程 7-10min 的改造。

## 1. 现状

### 1.1 调用链
```
前端「解析申报表」按钮
  → POST /rpm/applyForm/parseFromOss
  → RpmProjectApplyFormParseServiceImpl#parseFromOss
    → downloadOssBytes(oss)              # 全量下载到内存
    → RpmApplyFormPdfBoxParser#parse
      → extractText (PDFBox 文本层)
      → 若扫描件 → RpmApplyFormTesseractOcrTextExtractor#extractFromPdf   # 200 DPI 全页 OCR, ~3-5min
      → buildVo
        → extractMemberRegionFromPdf                                       # 450 DPI 成员区二次 OCR, ~3-5min
        → 模板匹配 + 成员解析
  → 同步返回 RpmApplyFormParseVo
```

### 1.2 问题
- **HTTP 线程阻塞**：单次解析 7-10min，Tomcat 默认 200 线程，10 个并发解析即占用 5% 线程池；网关/反代默认超时 60s，长任务必 504。
- **用户体验差**：前端转圈 7-10min，无进度反馈，刷新页面则任务丢失。
- **资源占用**：Tesseract native + PDF 渲染 BufferedImage 同时占用内存，多并发易 OOM。
- **无幂等**：用户重复点击会重复 OCR，浪费资源。
- **无法横向扩展**：OCR 任务绑定在 Web 节点，多实例部署时无法集中调度。

### 1.3 已做的缓解（不在本计划范围）
- P1#1 Tesseract 改 ThreadLocal 解决并发不安全
- P1#3 文件大小上限 50MB 拦截超大文件
- P2#6 BufferedImage.flush() 释放图像缓冲
- P2#1 成员区 OCR 失败 log.warn 而非静默

## 2. 方案对比

| 方案 | 描述 | 优点 | 缺点 | 工作量 |
|------|------|------|------|--------|
| **A. 异步任务表 + 前端轮询** | 提交时落任务表，独立线程池消费，前端轮询状态 | 进度可见、幂等、可扩展、可重试 | 需新表 + 线程池 + 轮询 API | 5-7 人天 |
| **B. 合并两次 OCR 为一次渲染** | 成员区从首次 200DPI 图裁剪放大，避免二次 `Loader.loadPDF` + 450DPI 渲染 | 改动小、无需新表 | 仍同步阻塞、成员区 DPI 降低识别率可能下降 | 1-2 人天 |
| **C. SSE / WebSocket 推送** | 异步执行 + 服务端推送进度 | 进度实时、无需轮询 | 需 WebSocket 基础设施、Nginx 配置、连接管理复杂 | 6-8 人天 |
| **D. 仅扩超时 + 限流** | 网关超时改 900s，Semaphore 限流 OCR 并发 | 改动最小 | 治标不治本、用户体验仍差、Tomcat 线程仍占用 | 0.5 人天 |

## 3. 推荐方案

**推荐 A（异步任务表 + 前端轮询）**，理由：

1. **用户体验**：进度可见（下载→文本提取→OCR→成员识别→完成），前端可显示百分比与当前阶段。
2. **幂等性**：同一 `projectId + ossId` 在 PENDING/RUNNING 状态时拒绝重复提交，避免重复 OCR。
3. **可扩展**：任务表解耦 Web 节点与 OCR 执行，未来可拆出独立 OCR Worker（如单独容器、GPU 节点）。
4. **可观测**：任务表记录耗时、失败原因、OCR 是否启用，便于运维与调参。
5. **可回滚**：若异步化失败，前端可回退到同步接口（保留 `parseFromOss` 作为 fallback）。
6. **与现有架构一致**：RuoYi 已有 `sys_oss`、`rpm_project_*` 等表，新增任务表符合现有模式；线程池可用 Spring `@Async` + `ThreadPoolTaskExecutor`。

**不推荐 C**：WebSocket 对 Nginx/反代配置要求高，且当前项目无实时推送基础设施，ROI 低。

**B 作为 A 的子任务**：在 A 实现后，可顺带优化 `buildVo` 内的二次 OCR（成员区从首次图裁剪），进一步缩短单任务耗时。本计划聚焦 A，B 列为后续优化。

**D 作为兜底**：A 上线前，先把网关超时从 60s 调到 900s + OCR 并发 Semaphore(2)，避免现状下用户频繁 504。

## 4. 涉及文件清单

### 4.1 新增
| 文件 | 用途 |
|------|------|
| `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/RpmApplyFormParseTask.java` | 任务表实体 |
| `.../domain/vo/RpmApplyFormParseTaskVo.java` | 任务状态查询 VO |
| `.../mapper/RpmApplyFormParseTaskMapper.java` | MyBatis-Plus Mapper |
| `.../service/IRpmApplyFormParseTaskService.java` | 任务服务接口 |
| `.../service/impl/RpmApplyFormParseTaskServiceImpl.java` | 任务服务实现：提交、查询、取消 |
| `.../service/support/applyform/RpmApplyFormOcrAsyncExecutor.java` | OCR 异步执行器（@Async + 进度回写） |
| `.../config/RpmApplyFormOcrAsyncPoolConfig.java` | OCR 线程池配置（核心 2、最大 4、队列 10） |
| `script/sql/rpm_apply_form_parse_task.sql` | 建表 SQL |
| 前端 `plus-ui-ts/src/api/rpm/applyFormParseTask.ts` | 任务 API |
| 前端 `plus-ui-ts/src/components/rpm/ApplyFormParseProgressDialog.vue` | 进度对话框 |

### 4.2 修改
| 文件 | 改动 |
|------|------|
| `RpmProjectApplyFormParseServiceImpl` | 新增 `submitParseTask(projectId, ossId)` 返回 taskId；保留 `parseFromOss` 作 fallback；抽取 `doParse(taskId, oss)` 供异步执行器调用 |
| `RpmApplyFormController`（若已有）或 `RpmProjectController` | 新增 `POST /rpm/applyForm/parseTask` 提交、`GET /rpm/applyForm/parseTask/{taskId}` 查询、`DELETE /rpm/applyForm/parseTask/{taskId}` 取消 |
| `application-dev.yml` / `application-prod.yml` | 新增 `rpm.apply-form.ocr-async.pool-*` 配置 |
| `application-prod.yml` 网关层 | `server.servlet.session.timeout` / Nginx `proxy_read_timeout` 不动（异步化后无需调） |
| 前端 `ApplyFormParsePreviewDialog.vue` | 改为提交任务后轮询，进度对话框替代单一 loading |

## 5. 数据库表设计（方案 A）

```sql
-- rpm_research_project 从库
CREATE TABLE rpm_apply_form_parse_task (
  task_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务主键',
  project_id     BIGINT       NOT NULL COMMENT '所属项目',
  oss_id         BIGINT       NOT NULL COMMENT '申报表附件 OSS ID',
  tenant_id      VARCHAR(20)  DEFAULT '000000' COMMENT '租户',
  task_status    VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/SUCCESS/FAILED/CANCELED',
  stage          VARCHAR(40)  DEFAULT NULL COMMENT '当前阶段：DOWNLOAD/EXTRACT_TEXT/OCR_FULL/OCR_MEMBER/PARSE_TEMPLATE/DONE',
  progress       INT          DEFAULT 0 COMMENT '0-100',
  enable_ocr     TINYINT      DEFAULT 0 COMMENT '是否启用 OCR',
  via_ocr        TINYINT      DEFAULT NULL COMMENT '实际是否走了 OCR',
  result_vo_json TEXT         DEFAULT NULL COMMENT '成功时的 RpmApplyFormParseVo JSON',
  fail_code      VARCHAR(40)  DEFAULT NULL COMMENT '失败错误码',
  fail_msg       VARCHAR(500) DEFAULT NULL COMMENT '失败消息',
  started_time   DATETIME     DEFAULT NULL,
  finished_time  DATETIME     DEFAULT NULL,
  elapsed_ms     BIGINT       DEFAULT NULL COMMENT '总耗时毫秒',
  create_by      BIGINT       DEFAULT NULL,
  create_time    DATETIME     DEFAULT NULL,
  update_time    DATETIME     DEFAULT NULL,
  del_flag       CHAR(1)      DEFAULT '0',
  PRIMARY KEY (task_id),
  KEY idx_project_oss (project_id, oss_id, task_status),
  KEY idx_tenant_status (tenant_id, task_status, create_time)
) COMMENT '申报表解析异步任务';
```

索引设计：
- `idx_project_oss`：幂等校验「同 project + oss 是否有 PENDING/RUNNING」
- `idx_tenant_status`：运维按租户查活跃任务

## 6. 前端轮询 API 契约

### 6.1 提交任务
```
POST /rpm/applyForm/parseTask
Body: { "projectId": 123, "ossId": 456 }
Response: { "code": 200, "data": { "taskId": 789, "status": "PENDING" } }
错误：
  - 409 { "msg": "已有解析任务进行中" }  # 幂等拦截
  - 400 { "msg": "文件过大(>50MB)，请拆分 PDF" }  # 沿用 P1#3 校验
```

### 6.2 查询任务
```
GET /rpm/applyForm/parseTask/{taskId}
Response: {
  "taskId": 789,
  "status": "RUNNING",
  "stage": "OCR_MEMBER",
  "progress": 65,
  "viaOcr": true,
  "elapsedMs": 245000,
  "resultVo": null,        # status=SUCCESS 时填充
  "failMsg": null           # status=FAILED 时填充
}
```

### 6.3 取消任务
```
DELETE /rpm/applyForm/parseTask/{taskId}
Response: { "code": 200, "msg": "已请求取消" }
注：仅 PENDING 可立即取消；RUNNING 标记 CANCELED，执行器在下一个阶段检查点退出。
```

### 6.4 前端轮询策略
- 提交后立即开始轮询，间隔 **2s**（OCR 阶段较长，无需秒级）。
- `status ∈ {PENDING, RUNNING}` 继续轮询；`status = SUCCESS` 停止并展示 `resultVo`；`status = FAILED/CANCELED` 停止并提示。
- 超时策略：总等待 **15min**（OCR 上限 ~10min + 余量），超时提示「解析超时，请改用手工录入或上传 docx」。
- 页面切换/关闭时停止轮询；任务在后台继续执行，用户重新进入页面时按 `projectId + ossId` 查活跃任务恢复进度。

## 7. 工作量估算

| 模块 | 任务 | 人天 |
|------|------|------|
| 后端 | 建表 SQL + 实体/Mapper/VO | 0.5 |
| 后端 | 任务服务（提交/查询/取消/幂等） | 1.0 |
| 后端 | 异步执行器 + 线程池配置 + 进度回写 | 1.5 |
| 后端 | Controller + 权限注解 + 异常映射 | 0.5 |
| 后端 | 抽取 `doParse` 复用现有 `parseFromOss` 逻辑 | 0.5 |
| 后端 | 单测：任务状态机、幂等、取消 | 1.0 |
| 前端 | 任务 API + 进度对话框 + 轮询 hook | 1.0 |
| 前端 | 集成到 `ApplyFormParsePreviewDialog` + 活跃任务恢复 | 0.5 |
| 联调 | 端到端 + 异常路径 + 多并发 | 0.5 |
| 文档 | 更新 README + handoff + 配置指南 | 0.5 |
| **合计** | | **7.0 人天** |

## 8. 风险与回滚

### 8.1 风险
| 风险 | 概率 | 影响 | 缓解 |
|------|------|------|------|
| 线程池满导致提交失败 | 中 | 用户提交报错 | 队列满时返回 503「OCR 繁忙，请稍后重试」；监控队列长度告警 |
| 任务表与 OSS 文件不一致（OSS 删除后任务仍 RUNNING） | 低 | 任务 FAILED | 执行器下载前校验 OSS 存在；定时清理 7 天前 PENDING 任务 |
| Tesseract native 崩溃拖垮 Worker 线程 | 低 | 线程池缩水 | 线程池 `setThreadNamePrefix("ocr-")` 隔离；崩溃告警；P1#1 ThreadLocal 已规避并发崩溃 |
| 前端轮询风暴 | 低 | DB 压力 | 2s 间隔 + 总 15min 超时；后端可加 Redis 计数限流 |
| 租户上下文丢失（@Async 默认无 ThreadLocal） | 中 | 数据权限错乱 | `TaskDecorator` 复制 `TenantContext`/`LoginUser` 到异步线程；或执行器内 `TenantHelper.dynamic(tenantId, () -> ...)` |

### 8.2 回滚方案
1. **保留同步接口**：`parseFromOss` 不删除，作为 fallback；前端可通过 feature flag 切换同步/异步。
2. **灰度**：配置项 `rpm.apply-form.async-enabled`（默认 false），按租户/角色开启。
3. **数据回滚**：任务表独立，不影响业务表；异常时 `DROP TABLE rpm_apply_form_parse_task` + 删除新文件即可。
4. **线程池降级**：`ocr-async.pool.core=0` 时回退到同步执行（@Async 检测到无可用线程时主线程执行）。

## 9. 后续优化（非本计划范围）

- **B 方案**：合并两次 OCR 为一次渲染，缩短单任务耗时至 ~5min。
- **OCR Worker 拆分**：任务表 + 独立 Worker 容器（Spring Cloud / 单独 JAR），Web 节点不跑 OCR。
- **结果缓存**：同 `ossId` 的 OCR 结果按文件 MD5 缓存（tessdata 不变则复用），避免重复 OCR。
- **进度细化**：OCR 阶段按页进度（`progress = 30 + pageIdx/pageCount * 50`）。
- **AI 辅助解析**：在 OCR 文本基础上接 LLM 抽取字段，提升识别率（roadmap 长期项）。

## 10. 决策清单（待用户确认后进入实现）

- [ ] 是否同意方案 A（异步任务表 + 轮询）？
- [ ] 线程池参数：核心 2 / 最大 4 / 队列 10 是否合适？（取决于部署并发量）
- [ ] 任务表放 `rpm_research_project` 从库还是主库？（OCR 不依赖 warm-flow，建议从库与业务表一致）
- [ ] 是否需要「结果缓存」随本计划一起做？（默认不做，列为后续优化）
- [ ] 前端轮询间隔 2s / 总超时 15min 是否可接受？
- [ ] 是否保留同步 `parseFromOss` 作为 fallback？（推荐保留至少 1 个版本）

---

*本计划由 2026-06-30 后端自查 P1#4 产出，仅设计文档，不含代码改动。实现需基于上述决策清单确认后另起 Epic。*

---

## 11. tessdata 版本号管理与缓存失效流程（2026-06-30 补充）

> 本节由主 agent 在 Epic 实现完成后追加，文档化 `ocr-cache.tessdata-version` 的升级时机与缓存失效操作，供运维与后续开发参考。

### 11.1 缓存键与版本号

- **完整键**：`ocr:parse:result:{ossId}:{fileMd5}:{tessdataVersion}`
- **版本号配置**：`rpm.apply-form.ocr-cache.tessdata-version`（默认 `v1`）
- **TTL**：7 天（`rpm.apply-form.ocr-cache.ttl-days`）
- **命中位置**：异步执行器内（下载 → 计算 MD5 → 查 Redis 缓存），命中跳过 OCR 直接 SUCCESS，约 1-2s 完成

### 11.2 何时递增 tessdata-version

| 场景 | 是否递增 | 理由 |
|------|----------|------|
| 升级 Tesseract 引擎版本（如 5.5.0 → 5.6.0） | ✅ 递增 | 引擎算法变化可能影响识别结果 |
| 升级 `chi_sim.traineddata` 语言包 | ✅ 递增 | 训练数据变化直接影响识别准确率 |
| 升级 `eng.traineddata` 或 `osd.traineddata` | ✅ 递增 | 同上 |
| 仅修改 `application-prod.yml` 的 `datapath` 路径 | ❌ 不递增 | 同一份 tessdata 仅换挂载路径，识别结果不变 |
| 修改 OCR 预处理参数（对比度/锐化/DPI） | ✅ 递增 | 预处理变化影响输入图像质量 |
| 修改 `RpmApplyFormMemberParser` 解析规则 | ✅ 递增 | 解析逻辑变化影响输出 |
| 修改 `RpmApplyFormOcrTextNormalizer` 文本归一化 | ✅ 递增 | 同上 |
| 仅重启 ruoyi-admin | ❌ 不递增 | 缓存键含版本号，重启不失效 |
| 仅修改 `member-region-*` 裁剪参数 | ✅ 递增 | 成员区裁剪变化影响 OCR 输入 |

### 11.3 升级流程（运维 SOP）

1. **准备新 tessdata**：在服务器 `/opt/rpm/tessdata`（或现用路径）替换 `chi_sim.traineddata` / `eng.traineddata` / `osd.traineddata`
2. **递增版本号**：修改 `application-prod.yml`：
   ```yaml
   rpm:
     apply-form:
       ocr-cache:
         tessdata-version: v2   # 由 v1 递增
   ```
3. **重启 ruoyi-admin**：使新版本号生效
4. **验证**：上传一份已知扫描 PDF，确认：
   - 任务表 `via_ocr=1`（走了 OCR 而非缓存）
   - 识别结果符合预期
   - Redis 中新键含 `:v2` 后缀（`redis-cli --scan --pattern 'ocr:parse:result:*:v2'`）
5. **清理旧缓存（可选）**：旧 `:v1` 键将在 7 天 TTL 后自动失效；如需立即清理：
   ```bash
   redis-cli --scan --pattern 'ocr:parse:result:*:v1' | xargs redis-cli del
   ```

### 11.4 紧急缓存清理

如发现缓存结果异常（如识别错误被缓存），可立即清理全部 OCR 缓存：

```bash
# 清理所有版本
redis-cli --scan --pattern 'ocr:parse:result:*' | xargs redis-cli del

# 仅清理某 ossId
redis-cli --scan --pattern 'ocr:parse:result:{ossId}:*' | xargs redis-cli del

# 仅清理某版本
redis-cli --scan --pattern 'ocr:parse:result:*:v1' | xargs redis-cli del
```

清理后下次解析将重新走 OCR 全流程（~7-10min），用户体验受影响，建议在低峰期操作。

### 11.5 版本号命名约定

- 格式：`v{正整数}`，如 `v1`、`v2`、`v10`
- **不要**用语义化版本（`v1.2.3`）或日期（`v20260630`），保持简单
- 每次递增 +1，不要跳号
- 在 `application-prod.yml` 注释中记录递增原因，例如：
  ```yaml
  tessdata-version: v2  # 2026-07-15 升级 chi_sim 至 5.6.0
  ```

### 11.6 待办（可选增强）

- [ ] admin 端点 `DELETE /rpm/applyForm/parseCache` 提供可视化缓存清理（按 ossId / 按版本 / 全清）
- [ ] 启动时日志打印当前 `tessdata-version` 与缓存键数量，便于运维确认
- [ ] tessdata 文件 MD5 自动校验：启动时计算 `chi_sim.traineddata` MD5 写入版本号，避免人工忘记递增
