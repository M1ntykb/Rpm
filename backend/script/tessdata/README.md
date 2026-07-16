# Tesseract 语言包目录

运行 `script/shell/rpm_install_tesseract.ps1` 自动下载；若网络不可用，请手动放置：

- eng.traineddata
- chi_sim.traineddata

下载：https://github.com/tesseract-ocr/tessdata/tree/main

配置（application-dev.yml 已默认启用 auto 探测本目录）：

```yaml
rpm:
  apply-form:
    ocr-enabled: true
    ocr-tesseract:
      enabled: true
      datapath: auto
```
