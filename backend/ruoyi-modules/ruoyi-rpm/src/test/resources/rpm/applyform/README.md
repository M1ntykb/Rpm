# 申报表 DOCX 样表夹具（test resources）

## 用途
使 `RpmApplyFormDocxStructureReaderTest` 等单测**不再依赖外部 %TEMP%**，支持 CI / 任意环境可重复运行。

**.doc 样表（可选）**：将同一份申报表在 Word 中「另存为 Word 97-2003 (.doc)」后，可放入：

- `%TEMP%\rpm_apply_sample.doc`，或
- `src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.doc`

用于 `RpmApplyFormDocParserTest` / `RpmApplyFormDocRegressionTest` 集成校验（无文件时该用例自动跳过）。

**Kanuka 段边界样表（可选，不提交仓库）：**

- 源文件示例：`3.科研项目申报表-刚果（金）kanuka矿区锂的成矿规律及赋存状态研究.doc`
- 复制到 `%TEMP%\rpm_kanuka_sample.doc` 后跑 `RpmApplyFormDocRegressionTest`

## 放置样表步骤（开发者/测试执行一次）
1. 在本地已验证通过的草稿项目中，下载「华北有色《科技研发项目申报表》」docx（或使用 5-25 联调样表 `科研项目申报表-科研项目管理系统.docx`）。
2. 将文件**复制**到本目录，文件名为：
   ```
   科研项目申报表-科研项目管理系统.docx
   ```
   （或保持原名，测试代码会优先查找标准名）。

3. 提交（注意：二进制文件可能被 .gitignore 忽略，需 `git add -f`）：
   ```powershell
   git add -f ruoyi-modules/ruoyi-rpm/src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.docx
   git commit -m "test: 纳入申报表 DOCX 样表夹具（RPM-ROADMAP 任务 1.1.2）"
   ```

## 测试加载优先级（代码已重构）
1. Classpath 资源：`rpm/applyform/科研项目申报表-科研项目管理系统.docx`（推荐，CI 友好）
2. 回退 %TEMP%\rpm_apply_sample.docx（兼容旧本地调试）
3. 均不存在 → 测试 skip + 清晰提示 "请复制样表到 test/resources 或 %TEMP% 后重跑"

## 验证
```powershell
mvn -pl ruoyi-modules/ruoyi-rpm test "-Dtest=RpmApplyFormDocRegressionTest,RpmApplyFormSectionBoundaryTest,RpmApplyFormDocxStructureReaderTest,RpmApplyFormTemplateParserTest,RpmApplyFormMemberParserTest"
```
期望：8 人成员 + 职称/职务分列断言通过，无 "sample not found" 跳过。

## 注意
- 样表含敏感信息？脱敏后提交（姓名/单位可保留用于测试匹配）。
- 更新样表后，同步更新本 README 的「5-25 验证关键字段」章节。
- 对应路线图：RPM-ROADMAP-2026Q2Q3.md 阶段一 1.1.2


## 夹具内容约定（2026-10-28）
成员表结构测试使用独立夹具 `rpm_apply_members_sample.docx`，包含 **1 张 8 列成员表**（表头含：姓名/性别/年龄/学历/专业/职称/职务/在本项目中所起的主要作用），数据行 8 人，与既有成员断言一致。这是代表性结构测试数据，不冒充真实上传文档。

`科研项目申报表-科研项目管理系统.docx` 保留仓库原有内容，用于基础申报表/附件解析；它没有 `w:tbl`，不能代替成员表夹具。不得为让成员表单测通过而覆盖原申报表内容。
---
*此夹具为 2026-05-25/26 DOCX 解析功能打磨收尾的一部分，确保「修改识别逻辑后」单测仍绿。*
