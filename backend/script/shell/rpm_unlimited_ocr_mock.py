"""Mock vLLM OpenAI API for Unlimited-OCR（无 GPU 验证 Java↔HTTP 链路）。

模拟两个端点：
  GET  /health               → 200 OK
  POST /v1/chat/completions  → 返回示例申报表 Markdown（含成员表 pipe table）

用法：
  python script/shell/rpm_unlimited_ocr_mock.py --port 10000
  java -jar ruoyi-admin/target/ruoyi-admin.jar --spring.profiles.active=dev,gpu-mock
"""

import argparse
import json
import time
from http.server import BaseHTTPRequestHandler, HTTPServer

SAMPLE_MARKDOWN = """# 科技研发项目申报表

填报单位：华北有色科技有限公司 2026年01月15日

项目名称：智能 OCR 识别系统研发 项目负责人：张三 项目总经费（万元）：50.00 申请经费（万元）：45.00 计划起止时间：2026.01-2026.12

## 项目研究的主要目的、意义和必要性

本项目旨在研发基于视觉语言模型的文档智能解析系统，解决传统 OCR 在复杂版式下的识别瓶颈。

## 项目研究工作基础及条件

团队已具备 PDF 解析、Tesseract OCR 全链路经验，拥有 GPU 服务器及标注数据集。

## 项目组主要成员情况

| 姓名 | 性别 | 年龄 | 学历 | 职称 | 职务 | 在项目中作用 |
| --- | --- | --- | --- | --- | --- | --- |
| 张三 | 男 | 38 | 博士 | 研究员 | 主任 | 项目负责 |
| 李四 | 女 | 32 | 硕士 | 工程师 | 副主任 | 核心研发 |
| 王五 | 男 | 40 | 本科 | 高工 | 技术总监 | 技术指导 |
| 赵六 | 女 | 28 | 硕士 | 工程师 | 成员 | 算法开发 |
| 孙七 | 男 | 35 | 本科 | 工程师 | 成员 | 系统集成 |

## 科研项目费用预算表

设备费：15.00万元
材料费：5.00万元
测试化验加工费：3.00万元
燃料动力费：1.00万元
差旅费：2.00万元
会议费：2.00万元
劳务费：8.00万元
专家咨询费：2.00万元
其他费用：2.00万元
"""


class MockVllmHandler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        print(f"[{time.strftime('%H:%M:%S')}] {self.address_string()} {fmt % args}")

    def do_GET(self):
        if self.path == "/health":
            self._json(200, {"status": "ok"})
        elif self.path == "/v1/models":
            self._json(200, {"object": "list", "data": [{"id": "baidu/Unlimited-OCR", "object": "model"}]})
        else:
            self._json(404, {"error": "not found"})

    def do_POST(self):
        if self.path == "/v1/chat/completions":
            body = self._read_body()
            stream = False
            try:
                req = json.loads(body)
                stream = req.get("stream", False)
            except Exception:
                pass
            if stream:
                self._stream_response()
            else:
                self._non_stream_response()
        else:
            self._json(404, {"error": "not found"})

    def _non_stream_response(self):
        resp = {
            "id": "mock-chatcmpl-001",
            "object": "chat.completion",
            "created": int(time.time()),
            "model": "baidu/Unlimited-OCR",
            "choices": [{
                "index": 0,
                "message": {"role": "assistant", "content": SAMPLE_MARKDOWN},
                "finish_reason": "stop"
            }],
            "usage": {"prompt_tokens": 128, "completion_tokens": 512, "total_tokens": 640}
        }
        self._json(200, resp)

    def _stream_response(self):
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Cache-Control", "no-cache")
        self.end_headers()
        chunks = [SAMPLE_MARKDOWN[i:i+40] for i in range(0, len(SAMPLE_MARKDOWN), 40)]
        for idx, chunk in enumerate(chunks):
            delta = {"id": "mock-chatcmpl-001", "object": "chat.completion.chunk",
                     "created": int(time.time()), "model": "baidu/Unlimited-OCR",
                     "choices": [{"index": 0, "delta": {"content": chunk}, "finish_reason": None}]}
            self.wfile.write(f"data: {json.dumps(delta)}\n\n".encode())
            self.wfile.flush()
        done = {"id": "mock-chatcmpl-001", "object": "chat.completion.chunk",
                "created": int(time.time()), "model": "baidu/Unlimited-OCR",
                "choices": [{"index": 0, "delta": {}, "finish_reason": "stop"}]}
        self.wfile.write(f"data: {json.dumps(done)}\n\n".encode())
        self.wfile.write(b"data: [DONE]\n\n")
        self.wfile.flush()

    def _read_body(self):
        length = int(self.headers.get("Content-Length", 0))
        return self.rfile.read(length) if length > 0 else b""

    def _json(self, code, obj):
        data = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)


def main():
    parser = argparse.ArgumentParser(description="Mock vLLM Unlimited-OCR API")
    parser.add_argument("--port", type=int, default=10000)
    parser.add_argument("--host", default="127.0.0.1")
    args = parser.parse_args()

    server = HTTPServer((args.host, args.port), MockVllmHandler)
    print(f"Mock vLLM Unlimited-OCR serving on http://{args.host}:{args.port}")
    print(f"  GET  /health")
    print(f"  POST /v1/chat/completions  (stream + non-stream)")
    print(f"  Sample Markdown: {len(SAMPLE_MARKDOWN)} chars, 5 members")
    print("Press Ctrl+C to stop.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down mock server...")
        server.shutdown()


if __name__ == "__main__":
    main()
