# 预算「其他」多条自定义 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 各大类预算「其他」改为加号动态新增 0～N 条空名称自定义行（编码 `*_OTHER` / `*_OTHER_2`…），去掉预置占位文案，并贯通申报/明细/执行/校验。

**Architecture:** 前后端统一「固定模板科目 + OTHER 族动态行」。固定科目仍全量保存；OTHER 族按正则识别、max+1 编号；父子汇总与支出合计将同族全部 OTHER 计入；关闭大类时删除该块 OTHER 行。

**Tech Stack:** Java (RuoYi-Vue-Plus / JUnit)、Vue 3 + Element Plus、TypeScript、vue-i18n

**Spec:** `docs/superpowers/specs/2026-07-17-rpm-budget-other-multi-custom-design.md`

---

## File map

| File | Responsibility |
|------|----------------|
| `backend/.../RpmApplyBudgetSubjectRules.java` | OTHER 族判定、固定科目集合、父子汇总、模板行（去掉 OTHER） |
| `backend/.../RpmProjectApplyBudgetServiceImpl.java` | 申报校验放宽、merge 追加 OTHER、defaultTemplate 去 OTHER |
| `backend/.../RpmProjectBudgetItemServiceImpl.java` | 在研批量保存支持动态 OTHER |
| `backend/.../RpmApplyBudgetSubjectRulesTest.java`（新建） | 规则单元测试 |
| `backend/.../RpmProjectApplyBudgetServiceImplValidationTest.java` | 更新/补充校验用例 |
| `plus-ui-ts/src/api/rpm/project/applyBudget/types.ts` | 模板去 OTHER、族工具函数、汇总/筛选 |
| `plus-ui-ts/src/composables/rpm/useApplyBudgetMajorBlocks.ts` | 加号/删除、关大类删 OTHER |
| `plus-ui-ts/.../ApplyFormBudgetSection.vue` | UI：＋ / 删 / 空名称 |
| `plus-ui-ts/.../project/index.vue` | 申报弹窗同步 |
| `plus-ui-ts/.../budget/item/index.vue` | 明细页同步 + merge + 保存过滤 |
| `plus-ui-ts/src/lang/zh_CN.ts` / `en_US.ts` | 文案 |

---

### Task 1: 后端科目规则 — OTHER 族与固定集合

**Files:**
- Modify: `backend/ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmApplyBudgetSubjectRules.java`
- Create: `backend/ruoyi-modules/ruoyi-rpm/src/test/java/org/dromara/rpm/service/support/RpmApplyBudgetSubjectRulesTest.java`

- [ ] **Step 1: 写失败测试（OTHER 族与汇总）**

在 `RpmApplyBudgetSubjectRulesTest.java` 中：

```java
@Test
void otherFamily_acceptsBaseAndSuffix() {
    assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER"));
    assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER_2"));
    assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("I03_OTHER_3"));
    assertFalse(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16"));
    assertFalse(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER_01")); // 禁止前导 0
    assertEquals("D16_OTHER", RpmApplyBudgetSubjectRules.otherFamilyBase("D16_OTHER_2"));
}

@Test
void recomputeParent_includesAllOtherFamilyRows() {
    List<RpmProjectBudgetItem> items = new ArrayList<>();
    items.add(item("D16", "五", "0"));
    items.add(item("D17", "软件", "10000"));
    items.add(item("D18", "专利权", "0"));
    items.add(item("D19", "非专利", "0"));
    items.add(item("D16_OTHER", "自定义A", "20000"));
    items.add(item("D16_OTHER_2", "自定义B", "5000"));
    RpmApplyBudgetSubjectRules.recomputeParentAmountsYuan(items);
    assertEquals(0, new BigDecimal("35000").compareTo(
        items.stream().filter(i -> "D16".equals(i.getSubjectCode())).findFirst().orElseThrow().getAmount()));
}

@Test
void countsTowardExpense_includesOtherFamilyLeaves() {
    assertTrue(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("D16_OTHER_2"));
    assertFalse(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("D16"));
    assertFalse(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("I03_OTHER"));
}
```

（`item(...)` 为测试内私有工厂。）

- [ ] **Step 2: 运行测试确认失败**

```bash
cd backend
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmApplyBudgetSubjectRulesTest test
```

Expected: 编译失败或方法不存在。

- [ ] **Step 3: 实现规则**

在 `RpmApplyBudgetSubjectRules`：

1. `OTHER_FAMILY_BASES`：`D01_OTHER`…`D31_OTHER`、`I03_OTHER`（与现模板 OTHER 基码一致）。
2. `FIXED_TEMPLATE_SUBJECT_CODES`：原 `TEMPLATE_SUBJECT_CODES` 去掉全部 OTHER 基码。
3. `isOtherFamilyCode(String)` / `otherFamilyBase(String)` / `nextOtherFamilyCode(String base, Collection<String> usedCodes)`（取 max 后缀 +1；无基码则返回 base）。
4. `isKnownSubjectCode(code)` = 固定集合含 code **或** OTHER 族合法。
5. `isTemplateSubjectCode`：改为 `isKnownSubjectCode`（或保留旧名并委托），避免调用方大面积改名；文档注明含义变为「已知合法科目」。
6. `defaultTemplateRows()`：**删除**所有 `*_OTHER` 行与占位中文名。
7. `EXPENSE_PARENT_TO_CHILDREN`：children **去掉**单一 `*_OTHER` 字符串；`recomputeParentAmountsYuan` 对每个 parent：固定 children 金额 + 所有 `otherFamilyBase(code)` 映射到该 parent 的 OTHER 行。  
   Parent↔OTHER 映射：`D01`↔`D01_OTHER`，…，`D20`/`D30`/`D31` standalone 同理；`I*` 无 parent 汇总。
8. `countsTowardExpenseTotal`：固定叶子（非 parent）**或**（OTHER 族且非 `I` 开头）为 true。

- [ ] **Step 4: 再跑测试通过**

```bash
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmApplyBudgetSubjectRulesTest test
```

Expected: PASS

- [ ] **Step 5: Commit**（仅当用户要求提交时执行；默认跳过）

---

### Task 2: 申报保存校验与 merge

**Files:**
- Modify: `backend/.../RpmProjectApplyBudgetServiceImpl.java`
- Modify: `backend/.../RpmProjectApplyBudgetServiceImplValidationTest.java`

- [ ] **Step 1: 更新/新增校验测试**

- 完整固定科目 + 0 条 OTHER → 通过  
- 固定科目 + `D16_OTHER` + `D16_OTHER_2` → 通过  
- 缺少某固定科目 → 失败  
- 非法码 / 重复码 → 失败  
- 仅 OTHER 无固定 → 失败  

- [ ] **Step 2: 改 `validateApplyBudgetItems`**

```java
// 伪逻辑
for each item:
  code must isKnownSubjectCode
  count[code]++
duplicates → error
for each FIXED_TEMPLATE_SUBJECT_CODES: must appear exactly once
OTHER family codes: each appears at most once (already via duplicates); 0..N ok
// 不再要求 codeCount.size() == TEMPLATE_SUBJECT_CODES.size()
```

- [ ] **Step 3: 改 `defaultTemplateLines` / 本地 `EXPENSE_PARENT_TO_CHILDREN`**

- 与 Rules 对齐：去掉 OTHER 行；parent children 不含单一 OTHER。  
- 优先改为直接调用 `RpmApplyBudgetSubjectRules`，删除 Impl 内重复 static map（若改动面可控）。

- [ ] **Step 4: 改 `mergeApplyLinesWithTemplate`**

1. 按固定模板铺行并回填 DB；  
2. 将 DB 中 OTHER 族且「应保留」的行按 `sortOrder` 追加（金额>0 或名称非空且非旧占位「其他（可修改费用项目名称）」）。  
3. `recomputeParentAmounts*` 使用 Rules 新逻辑（含全部 OTHER）。

- [ ] **Step 5: 跑校验测试**

```bash
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmProjectApplyBudgetServiceImplValidationTest,RpmApplyBudgetSubjectRulesTest test
```

Expected: PASS

---

### Task 3: 在研预算明细批量保存支持动态 OTHER

**Files:**
- Modify: `backend/.../RpmProjectBudgetItemServiceImpl.java`（`saveApplyBudgetTable`）
- Modify: `backend/.../RpmProjectBudgetItemServiceImplValidationTest.java`（如有相关断言则更新）

- [ ] **Step 1: 重写 merge 策略**

当前只遍历 `defaultTemplateRows()`，会丢掉 `*_OTHER_2`。改为：

1. 校验每条 incoming：`isKnownSubjectCode`；金额 ≥ 0；OTHER 若金额>0 则 `subjectName` 非空。  
2. 构建 `merged`：  
   - 全部固定模板行（incoming 覆盖金额/备注；固定名不可被改成空，OTHER 不在固定集）；  
   - 再追加 incoming 中所有 OTHER 族行（保留 `itemId` 若按 code 能匹配 existing）。  
3. `recomputeParentAmountsYuan(merged)`。  
4. 写库：对 merged upsert；**删除** existing 中不在 merged 的行（尤其旧占位 OTHER / 已删自定义）。  

- [ ] **Step 2: 跑相关测试**

```bash
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmProjectBudgetItemServiceImplValidationTest test
```

---

### Task 4: 前端 types — 模板与 OTHER 工具

**Files:**
- Modify: `plus-ui-ts/src/api/rpm/project/applyBudget/types.ts`

- [ ] **Step 1: 从 `DEFAULT_APPLY_BUDGET_TEMPLATE` 删除全部 `*_OTHER` 行**

- [ ] **Step 2: 更新 `APPLY_BUDGET_PARENT_CHILDREN` / `APPLY_BUDGET_MAJOR_BLOCKS`**

- `childCodes` / `extraLeafCodes` **不再**静态包含 `*_OTHER`。  
- Block 增加 `otherFamilyBase?: string`（如 D16 → `D16_OTHER`，收入块 → `I03_OTHER`）。

- [ ] **Step 3: 新增导出函数**

```ts
export const APPLY_BUDGET_OTHER_FAMILY_BASES = [...] as const;

export function isApplyBudgetOtherFamilyCode(code?: string): boolean { /* 与后端正则一致 */ }
export function applyBudgetOtherFamilyBase(code: string): string | undefined { ... }
export function nextApplyBudgetOtherFamilyCode(base: string, usedCodes: Iterable<string>): string { ... }
export function isApplyBudgetCustomSubjectRow(code?: string): boolean {
  return isApplyBudgetOtherFamilyCode(code);
}
export function shouldDisplayOtherFamilyRow(row: { subjectName?: string; amountWan?: number; amount?: number }): boolean {
  const name = (row.subjectName ?? '').trim();
  const amt = Number(row.amountWan ?? (row as any).amount ?? 0);
  if (amt > 0) return true;
  if (!name) return false;
  if (name.includes('可修改费用项目名称')) return false;
  return true;
}
```

- [ ] **Step 4: 更新 `getApplyBudgetRowsForBlockFull` / `recomputeApplyBudgetParentAmountsWan` / `clearApplyBudgetBlockAmounts` / `blockHasRecognizedAmount` / `getApplyBudgetBlockFilterOptionCodes`**

- Full rows = 固定结构行 + lines 中属于该块 `otherFamilyBase` 的 OTHER 族行。  
- Parent 汇总 = 固定 children + 同族 OTHER。  
- clear：固定行清零；**从 lines 数组 splice 掉该块全部 OTHER 族行**。  
- Filter options = 固定可选项 + 当前已存在 OTHER 行 codes。  
- `isExecutableBudgetItemSubjectCode`：排除 parent 与 `I01`/`I02`；OTHER 族（含 I03_OTHER*）中支出 OTHER 可执行；`I03_OTHER*` 仍排除（与现「排除 I 开头」一致——保持 `startsWith('I')` 则专项拨款不可执行）。

---

### Task 5: composable — 加号 / 删除

**Files:**
- Modify: `plus-ui-ts/src/composables/rpm/useApplyBudgetMajorBlocks.ts`

- [ ] **Step 1: 增加 API**

```ts
function addCustomOtherRow(block: ApplyBudgetMajorBlock) {
  const base = block.otherFamilyBase;
  if (!base) return;
  const code = nextApplyBudgetOtherFamilyCode(base, lines.value.map(l => l.subjectCode!).filter(Boolean));
  lines.value.push({ subjectCode: code, subjectName: '', amountWan: 0, sortOrder: ..., remark: '' });
  majorEnabled[block.key] = true;
}

function removeCustomOtherRow(subjectCode: string) {
  const i = lines.value.findIndex(l => l.subjectCode === subjectCode);
  if (i >= 0 && isApplyBudgetOtherFamilyCode(subjectCode)) lines.value.splice(i, 1);
  recompute...
}
```

- [ ] **Step 2: `onMajorEnabledChange(false)` 走 `clearApplyBudgetBlockAmounts`（已含删 OTHER）**

- [ ] **Step 3: 导出 `addCustomOtherRow` / `removeCustomOtherRow`**

---

### Task 6: UI — ApplyFormBudgetSection + 申报弹窗 + 预算明细

**Files:**
- Modify: `plus-ui-ts/src/views/rpm/project/components/ApplyFormBudgetSection.vue`
- Modify: `plus-ui-ts/src/views/rpm/project/index.vue`（预算表区域，与 Section 对齐）
- Modify: `plus-ui-ts/src/views/rpm/project/budget/item/index.vue`
- Modify: `plus-ui-ts/src/lang/zh_CN.ts`、`en_US.ts`

- [ ] **Step 1: 表格 UI**

- 可编辑态：表下方 `el-button` icon Plus「添加自定义费用项」。  
- 自定义行：`el-input` v-model `subjectName`，placeholder 用 i18n（空提示「费用项目名称」），**无默认文案**。  
- 自定义行操作列：删除按钮。  
- 固定行无删除。

- [ ] **Step 2: merge / 保存**

`mergeTemplateWithApiRows`：

```ts
const fixed = DEFAULT_APPLY_BUDGET_TEMPLATE.map(...) // 回填固定
const others = rows.filter(r => isApplyBudgetOtherFamilyCode(r.subjectCode) && shouldDisplayOtherFamilyRow(...))
  .map(toApplyBudgetLine)
return [...fixed, ...others] // 或按块插入；展示由 getApplyBudgetRowsForBlockFull 按块收集即可，全局 lines 数组顺序不强制
```

保存前：

- OTHER 行金额>0 且名称为空 → `msgError` 并中止。  
- OTHER 行名称空且金额 0 → 丢弃不提交。  
- 提交固定全量 + 剩余 OTHER。

- [ ] **Step 3: i18n**

- `descriptionHtml`：改为说明「加号新增自定义费用项；开关关闭整类；多选筛选…」  
- `addCustomLine` / `customSubjectPlaceholder` / `removeCustomLine` / 校验文案。

- [ ] **Step 4: 确认 `budget/item` 加载后仍调用 `syncMajorEnabledFromLines()`**（勿用 `resetMajorAndFilters`）

---

### Task 7: 联调验收

- [ ] **Step 1: 后端测试套件**

```bash
cd backend
mvn -pl ruoyi-modules/ruoyi-rpm -Dtest=RpmApplyBudgetSubjectRulesTest,RpmProjectApplyBudgetServiceImplValidationTest,RpmProjectBudgetItemServiceImplValidationTest test
```

- [ ] **Step 2: 前端手测清单（对照 spec §7）**

1. 新申报：无预置「其他」行；＋ 可加多条空名称；可删。  
2. 保存再开：`*_OTHER` / `*_OTHER_2` 仍在。  
3. 大类合计含自定义项。  
4. 预算明细页一致；有金额大类自动填报。  
5. 执行下拉可见自定义叶子（非 I 族）。  
6. 旧占位其他+0 不展示。  
7. 关大类后再开：无残留空 OTHER。

- [ ] **Step 3: 将 spec 状态改为「已实现（待手测验收）」**

---

## Spec coverage check

| Spec 项 | Task |
|---------|------|
| 加号多条、空名称 | 5–6 |
| 编码 `*_OTHER_N` | 1、4、5 |
| 默认不预置 OTHER | 1、4 |
| 历史占位隐藏 | 2、4、6 |
| 关大类删 OTHER | 4–5 |
| 后端校验放宽 | 2 |
| 在研批量保存 | 3 |
| 执行可选 | 4 `isExecutable...` |
| 导出用用户名 | 2 merge 后已有 name，导出沿用 items |

## Placeholder scan

无 TBD /「类似 Task N」占位。
