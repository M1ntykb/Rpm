# Unlimited-OCR 侧车部署指南（RPM 申报表）



本文说明如何为 RPM 申报表扫描 PDF 识别部署 [Baidu Unlimited-OCR](https://github.com/baidu/Unlimited-OCR) GPU 侧车，并通过 Java HTTP 客户端接入。



## 架构



```

ruoyi-admin (Java)  --HTTP-->  vLLM/SGLang (:10000/v1/chat/completions)

     |                              |

 RpmApplyFormUnlimitedOcrTextExtractor   baidu/Unlimited-OCR 模型

```



- Java 侧 **不嵌入** Python/Transformers；仅通过 OpenAI 兼容 API 调用。

- 配置项：`rpm.apply-form.ocr-unlimited.*`（默认 `enabled: false`）。

- 引擎路由：`rpm.apply-form.ocr-engine` = `tesseract` | `unlimited` | `composite`。

- **GPU 推荐**：`backend: vllm` + Docker 镜像 `vllm/vllm-openai:unlimited-ocr`。



## 快速开始（Windows + NVIDIA GPU）



### 1. 启动 GPU 侧车



```powershell

cd RuoYi-Vue-Plus-5.X

.\script\shell\rpm_unlimited_ocr_sidecar.ps1 -Action start

```



或手动：



```powershell

docker compose -f docker/unlimited-ocr/docker-compose.gpu.yml up -d

curl http://127.0.0.1:10000/health

```



Docker 将容器内 vLLM 端口 `8000` 映射到宿主机 `10000`，与 Java 默认 `base-url` 一致。



### 2. 启动 ruoyi-admin（启用 gpu profile）



```powershell

mvn -pl ruoyi-admin -am package -DskipTests

java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev,gpu

```



`application-gpu.yml` 会自动：



- `ocr-engine: composite`（Unlimited 可用则优先，否则 Tesseract）

- `ocr-unlimited.enabled: true`

- `backend: vllm`，`model: baidu/Unlimited-OCR`

- prompt 含必需的 `<image>` 前缀



### 3. 验证



1. 日志出现 `Unlimited-OCR client ready baseUrl=http://127.0.0.1:10000`

2. 申报页上传扫描 PDF，解析结果 `ocrEngine=unlimited`

3. 侧车状态：`.\script\shell\rpm_unlimited_ocr_sidecar.ps1 -Action status`



## 前置条件



- NVIDIA GPU + CUDA（**实测最低 8GB VRAM；6GB 笔记本 GPU 权重加载后无 KV cache 空间，无法运行**。建议 12GB+ 稳定跑多页 PDF）

- Docker Desktop 已启用 **GPU support** / WSL2 NVIDIA 驱动

- ruoyi-admin 与侧车网络互通（同机 `127.0.0.1:10000`）

> 本机 RTX 3060 Laptop 6GB 已验证：模型权重(~4.5GB BF16)可加载，但 KV cache 分配失败。
> 6GB 环境请继续使用 Tesseract（`ocr-engine: tesseract`），待 12GB+ GPU 再切 `composite`。



## 方式一：vLLM Docker（GPU 推荐）



官方 Recipe：<https://recipes.vllm.ai/baidu/Unlimited-OCR>



仓库已提供 [`docker/unlimited-ocr/docker-compose.gpu.yml`](../docker/unlimited-ocr/docker-compose.gpu.yml)，内含：



- `--logits_processors ... NGramPerReqLogitsProcessor`（必需，防重复 token）

- `--no-enable-prefix-caching`、`--mm-processor-cache-gb 0`

- 端口映射 `10000:8000`



Hopper GPU 可选镜像：`vllm/vllm-openai:unlimited-ocr-cu129`



## 方式二：SGLang



参考 Unlimited-OCR README；Java 配置：



```yaml

rpm:

  apply-form:

    ocr-unlimited:

      backend: sglang

      base-url: http://127.0.0.1:10000

      model: Unlimited-OCR

```



## ruoyi-admin 手动配置



`application-dev.yml` / `application-prod.yml`：



```yaml

rpm:

  apply-form:

    ocr-engine: composite

    ocr-enabled: true

    ocr-unlimited:

      enabled: true

      backend: vllm

      base-url: http://127.0.0.1:10000

      model: baidu/Unlimited-OCR

      prompt: "<image>Multi page parsing."

      pdf-dpi: 300

      ngram-window: 1024

      request-timeout-ms: 1200000

    ocr-cache:

      engine-version: v1

```



回滚：设 `ocr-engine: tesseract` 且 `ocr-unlimited.enabled: false`，或去掉 `gpu` profile。



## vLLM 与 SGLang 差异（Java 客户端已适配）



| 项 | vLLM | SGLang |

|----|------|--------|

| 默认端口 | 8000（compose 映射到 10000） | 10000 |

| prompt | 必须含 `<image>` 前缀 | 可选 |

| ngram 参数 | `extra_body.vllm_xargs` | `custom_params` |

| 响应 | 非流式 JSON | SSE 流式 |

| 输出清理 | 需剥离 `<\|ref\|>` / `<\|det\|>` 标记 | Markdown 为主 |



## 无 GPU 环境验证（Mock）

无需 GPU 即可验证 Java↔HTTP 全链路：

```powershell
# 1. 启动 mock vLLM API（模拟 /health + /v1/chat/completions）
python script/shell/rpm_unlimited_ocr_mock.py --port 10000

# 2. 跑 mock 集成测试（自动连 127.0.0.1:10000）
mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false `
  "-Dtest=RpmApplyFormUnlimitedOcrMockIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false"
```

测试输出应包含：
```
[MOCK INTEGRATION] templateName=华北有色科技研发项目申报表(pdf-OCR)
[MOCK INTEGRATION] members=5
```

或启动完整后端连 mock（不依赖 GPU/真实模型）：
```powershell
java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev,gpu-mock
```

## 无 GPU 环境生产

保持 `ocr-unlimited.enabled: false`，使用 Tesseract（`ocr-tesseract.enabled: true`）。
已启用 `member-region-fallback-only` 以减少双 OCR 耗时。



## 参考



- [Unlimited-OCR GitHub](https://github.com/baidu/Unlimited-OCR)

- [vLLM Recipe](https://recipes.vllm.ai/baidu/Unlimited-OCR)

- [RPM README 申报表 OCR 章节](../README.md)

