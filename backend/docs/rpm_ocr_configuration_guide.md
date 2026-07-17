# RPM 申报表 OCR 配置与优化指南

## 概述

本指南说明如何配置和优化 RPM 模块的 Tesseract OCR 功能，用于扫描 PDF 申报表的智能识别。

> **发票识别**：经费模块电子发票 PDF 复用同一套 OCR 引擎（`rpm.invoice.ocr-enabled` + `rpm.apply-form.ocr-*`）。详见 [rpm_invoice_contract_guide.md](./rpm_invoice_contract_guide.md)。

## 前置条件

1. Windows 操作系统
2. Tesseract OCR 已安装（使用脚本自动安装）
3. 中文语言包 `chi_sim` 已下载
4. 项目依赖 `tess4j` 已存在（pom.xml）

## 快速开始

### 安装方式一：自动安装（推荐）

```powershell
# 在项目根目录执行
.\script\shell\rpm_install_tesseract.ps1
```

此脚本将：
- 下载并安装 Tesseract OCR v5.5.0
- 下载中文/英文语言包到 `script/tessdata`
- 配置环境变量 `TESSDATA_PREFIX`
- 验证安装

**注意**：需要网络连接访问 GitHub。如遇下载失败，请使用手动安装方式。

### 安装方式二：手动安装（网络受限时使用）

#### 步骤 1：下载 Tesseract 安装程序

访问以下地址之一，下载 `tesseract-ocr-w64-setup-v5.5.0.20241111.exe`：

- 主站：https://github.com/UB-Mannheim/tesseract/releases/tag/v5.5.0
- 镜像：https://digi.bib.uni-mannheim.de/tesseract/

#### 步骤 2：安装 Tesseract

运行安装程序，建议配置：
- 安装路径：`F:\Code\RuoYi-Vue-Plus-5.X\tesseract-ocr`
- 勾选 "Add to PATH"（添加到系统环境变量）
- 选择需要的语言（或安装后手动下载语言包）

#### 步骤 3：下载语言包

创建目录 `script/tessdata`，然后下载以下文件：

| 文件 | 大小 | 用途 |
|------|------|------|
| [chi_sim.traineddata](https://github.com/tesseract-ocr/tessdata/raw/main/chi_sim.traineddata) | ~50MB | 简体中文识别（必需） |
| [chi_sim_vert.traineddata](https://github.com/tesseract-ocr/tessdata/raw/main/chi_sim_vert.traineddata) | ~2MB | 简体中文竖排（可选） |
| [eng.traineddata](https://github.com/tesseract-ocr/tessdata/raw/main/eng.traineddata) | ~25MB | 英文识别（必需） |
| [osd.traineddata](https://github.com/tesseract-ocr/tessdata/raw/main/osd.traineddata) | ~1MB | 方向检测（推荐） |

或使用 Git 克隆完整语言包：
```bash
git clone https://github.com/tesseract-ocr/tessdata.git script/tessdata
```

#### 步骤 4：配置环境变量

添加系统环境变量：
- **变量名**：`TESSDATA_PREFIX`
- **变量值**：`F:\Code\RuoYi-Vue-Plus-5.X\script\tessdata`

验证 PATH 包含：
- `F:\Code\RuoYi-Vue-Plus-5.X\tesseract-ocr\bin`

#### 步骤 5：验证安装

打开新的命令提示符窗口：
```cmd
tesseract --version
tesseract --list-langs
```

应显示版本信息和可用语言列表（包含 chi_sim）。

#### 步骤 6：重启开发环境

- 关闭 Cursor/IDEA/VSCode
- 重新打开以加载新的环境变量
- 重启后端服务 `ruoyi-admin.jar`

### 2. 配置 application-dev.yml

```yaml
rpm:
  apply-form:
    # 启用扫描 PDF OCR（文本层不足时自动回退）
    ocr-enabled: true
    ocr-tesseract:
      # 启用 Tess4j 实现
      enabled: true
      # 语言包目录: auto=自动探测，或指定绝对路径如 F:/Code/.../script/tessdata
      datapath: auto
      # 语言: chi_sim=简体中文, eng=英文, chi_sim+eng=双语
      language: chi_sim+eng
      # 渲染 DPI: 越高越精确但越慢 (推荐 200-450)
      dpi: 200
      # 最大处理页数
      max-pages: 15
      # 页面分割模式: 3=全自动, 4=单列, 6=单块文本
      page-seg-mode: 3
      # 成员表区域 OCR（高 DPI 专用）
      member-region-enabled: true
      member-region-dpi: 450
      member-region-page: 3  # 0-based，华北有色样表第4页
      member-region-top-ratio: 0.42    # 裁剪起点（页高比例）
      member-region-bottom-ratio: 0.92 # 裁剪终点
      member-region-page-seg-mode: 4   # 成员表用单列模式
```

### 3. 健康检查

```powershell
# 检查 OCR 环境就绪状态
.\script\shell\rpm_ocr_health_check.ps1 -All
```

### 4. 运行冒烟测试

```powershell
# DOCX 全字段验证
$env:RPM_MYSQL_PWD='123456'
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict

# 带 OCR 的 PDF 验证（需要 PDF 附件 ID）
.\script\shell\rpm_applyform_parse_smoke.ps1 -IncludePdfParse -PdfOssId 1234567890 -Strict
```

## 配置参数详解

### DPI 设置

| 场景 | DPI | 说明 |
|------|-----|------|
| 常规文本识别 | 200 | 速度与精度平衡 |
| 表格识别 | 300 | 更好的行列对齐 |
| 成员表精细识别 | 450 | 小字体清晰识别 |

### PSM (Page Segmentation Mode)

| 值 | 模式 | 适用场景 |
|----|------|----------|
| 3 | 全自动 | 通用场景 |
| 4 | 单列 | 成员表、列表 |
| 6 | 单块文本 | 正文段落 |

### 成员表区域裁剪参数

华北有色样表（8页）的典型配置：
- `member-region-page: 3` - 第4页（0-based）
- `member-region-top-ratio: 0.42` - 从页面 42% 高度开始
- `member-region-bottom-ratio: 0.92` - 到页面 92% 高度结束

**如何找到最佳参数**：
1. 使用调试脚本提取区域：
   ```powershell
   .\script\shell\rpm_applyform_member_debug.ps1 -PdfPath "样表.pdf"
   ```
2. 查看生成的 `ocr-member-region.txt`
3. 调整比例直到包含完整成员表

## 故障排查

### 症状：Tesseract 未初始化

```
日志: Tesseract OCR unavailable: tessdata path not found
```

**解决**：
```powershell
# 检查环境变量
$env:TESSDATA_PREFIX
# 如果为空，手动设置或重新运行安装脚本
[Environment]::SetEnvironmentVariable("TESSDATA_PREFIX", "F:\Code\...\script\tessdata", "Machine")
# 重启 IDEA 和后端服务
```

### 症状：成员识别为 0 或很少

**诊断步骤**：
1. 确认 `ocr-enabled: true` 和 `ocr-tesseract.enabled: true`
2. 运行健康检查：`.\rpm_ocr_health_check.ps1 -All`
3. 查看 parseNotes 是否包含 "OCR 已启用"
4. 调整 `member-region-page` 和裁剪比例

**参数调优**：
```yaml
member-region-dpi: 450  # 提高 DPI
member-region-top-ratio: 0.38    # 扩大裁剪范围
member-region-bottom-ratio: 0.97
```

### 症状：中文识别乱码

**检查**：
- `chi_sim.traineddata` 是否存在于 `TESSDATA_PREFIX` 目录
- `language: chi_sim+eng` 配置正确

**重新下载语言包**：
```powershell
Remove-Item "$env:TESSDATA_PREFIX\chi_sim.traineddata" -Force
.\script\shell\rpm_install_tesseract.ps1
```

## 性能优化

### 大文件处理

```yaml
max-pages: 15  # 限制页数，避免超大 PDF
```

### 超时配置

后端调用已内置 120 秒超时。如需调整：
- 冒烟脚本 `-TimeoutSec 120`
- 前端 axios 配置 `timeout: 120000`

## 验证清单

- [ ] Tesseract 安装: `tesseract --version`
- [ ] 语言包就绪: `tesseract --list-langs` 包含 chi_sim
- [ ] 后端配置: `ocr-tesseract.enabled: true`
- [ ] 重启后端: 环境变量生效
- [ ] 健康检查通过: `.\rpm_ocr_health_check.ps1 -All`
- [ ] 冒烟测试: `.\rpm_applyform_parse_smoke.ps1 -Strict`

## 参考

- [Tesseract 文档](https://github.com/tesseract-ocr/tesseract/wiki)
- [Tess4j 项目](https://github.com/nguyenq/tess4j)
- RPM 交接文档: `docs/rpm_session_handoff.md`
