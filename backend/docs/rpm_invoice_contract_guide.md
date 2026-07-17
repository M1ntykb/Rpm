# 科研经费：发票识别与项目合同

## 功能概览

| 模块 | 菜单位置 | 说明 |
|------|----------|------|
| 账单上传 | 科研管理 → 科研经费 → 账单上传 | 登记账单表单 + 本地解析 OFD/PDF/XML；按申报经费预算表科目分类（含超预算）；可确认入账为预算执行（**不做税局验真**） |
| 项目合同 | 科研管理 → 科研经费 → 项目合同 | 按项目挂接的科研合同台账（裁剪自主营合同评审字段，无 OA 多级审批） |

## SQL 部署

1. **从库** `rpm_research_project` 执行：`backend/script/sql/rpm_invoice_contract_slave.sql`
2. **主库** `ry_vue_5.x` 执行：`backend/script/sql/rpm_invoice_contract_menu_dict.sql`
3. 重新登录或清菜单缓存后，侧栏「科研经费」下可见新菜单；角色 2001/2002/2003 已绑定 `rpm:invoice:*` / `rpm:contract:*`

## 发票解析策略

1. **XML**：结构化读取常见增值税电子发票/数电票节点（`InvoiceNo`/`fphm`/`jshj` 等）
2. **PDF**：先 PDFBox 文本层；不足时复用申报表 OCR（`RpmApplyFormOcrTextExtractor` / Tess4j 或 Unlimited）
3. **OFD**：按 ZIP 解压内部 XML 尝试解析；失败时提示改用 XML/PDF
4. **外部 API**：`rpm.invoice.external.enabled=false`（默认）。税中网 `fpcy.taxchina.cn` 为 SaaS 产品页，无公开免登录开发文档；拿到密钥后实现 `InvoiceExternalParseClient` 并配置 `base-url` / `parse-path` / `app-key`

### 配置（`application-*.yml`）

```yaml
rpm:
  invoice:
    ocr-enabled: true          # 复用 apply-form OCR 引擎与 tessdata
    ocr-max-pages: 3
    external:
      enabled: false
      base-url: ''
      parse-path: ''
      app-key: ''
      app-secret: ''
```

生产环境若 `rpm.apply-form.ocr-enabled=false`，扫描 PDF 发票仅能依赖文本层；请按 `rpm_ocr_configuration_guide.md` 开启 Tesseract。

## API 摘要

### 发票 `/rpm/project/invoice`

- `GET /list`、`GET /{id}`
- `POST /parse` body: `{ projectId, ossIds[] }` → 识别结果（未落库）
- `POST` / `PUT` / `DELETE`：保存与维护
- `POST /toExecution` body: `{ invoiceIds[], budgetItemId?, executionType? }` → 写入 `rpm_budget_execution`

### 合同 `/rpm/project/contract`

- 标准 CRUD + `POST /export`

## 本地冒烟清单

1. 执行上述两段 SQL，登录后侧栏出现「发票识别」「项目合同」
2. 选在研项目，上传样例 XML 电子发票 → 识别 → 勾选保存 → 确认入账 → 预算执行列表出现对应流水
3. 上传扫描 PDF（OCR 已开）→ 核对价税合计/号码可编辑
4. 项目合同：新增研发合作合同，填写甲乙方与金额，附件上传，列表筛选 `projectId` 正常
5. 项目管理抽屉「经费相关」可深链到发票/合同页

## 合同附件识别

- `POST /rpm/project/contract/parse` body: `{ projectId, ossIds[] }`（取首个附件）→ 识别结果（未落库）
- 本地启发式：PDF 文本层 / DOCX + 可选 OCR；抽取甲乙方、金额、日期、主要条款等
- 前端「新增/修改合同」附件区提供「识别并填入表单」；结果需人工核对后保存
- 当前为通用规则；提供真实合同模版后可按版式精调准确率

## 边界说明

- 不调用税局查验接口；识别结果一律人工确认后再入账
- 合同无 Warm-Flow 审批；状态字典：`DRAFT` / `EFFECTIVE` / `EXPIRED` / `TERMINATED`
- 金额库内单位为**元**（与预算执行一致）
- 合同识别不做外部验真；旧版 `.doc` 需转 DOCX/PDF
