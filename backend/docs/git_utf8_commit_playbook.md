# Git 中文编码稳定提交手册（PowerShell）

## 背景

在 Windows PowerShell 下，中文提交信息偶发显示为 `????`，常见原因是：

- 控制台代码页不是 UTF-8（非 65001）。
- 通过 here-string/管道直接传入 `git commit` 时，消息编码被终端或 shell 转码。
- Git 实际已提交成功，但终端显示乱码，影响审阅与追溯。

## 目标

统一采用“**UTF-8 文件承载提交消息** + `git commit -F`”的方式，规避终端编码差异。

## 推荐做法（固定流程）

1. 在仓库根目录执行脚本：

```powershell
.\script\shell\git_commit_utf8.ps1 `
  -Title "feat(rpm): 统一事务写路径锁行并补齐并发回归单测" `
  -Body "对 RPM 模块关键读改写入口统一改为 FOR UPDATE，并补齐锁行为单测。"
```

2. 脚本默认会执行：
   - `git add -A`
   - `git commit -F <utf8_message_file>`
   - `git push origin master`

3. 若只想提交不推送：

```powershell
.\script\shell\git_commit_utf8.ps1 -Title "docs: update handoff" -NoPush
```

4. 若推送到其他分支：

```powershell
.\script\shell\git_commit_utf8.ps1 -Title "chore: message" -Branch "feature/xxx"
```

## 关键原则（后续一律遵守）

- 不再使用 here-string 直接 pipe 到 `git commit -F -` 作为首选方式。
- 一律优先使用 `UTF-8` 文件 + `git commit -F <file>`。
- 提交前先看 `git status --short`，避免空提交或误提交。

## 故障排查

- **报错“不是 Git 仓库”**：先 `cd` 到项目根目录再执行。
- **报错“没有可提交的变更”**：确认文件已修改且未被 `.gitignore` 排除。
- **推送失败**：检查远程权限或分支保护；可先加 `-NoPush` 完成本地提交。
