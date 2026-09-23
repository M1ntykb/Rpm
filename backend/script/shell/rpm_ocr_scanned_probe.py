# -*- coding: utf-8 -*-
"""扫描件 OCR 实测：本地生成「纯图片 PDF」（无文本层），跑 parseTask 验证 Tesseract OCR_FULL 链路。"""
import os
import sys
import time
import urllib.parse

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.stdout.reconfigure(encoding="utf-8")

import rpm_upgrade_special_e2e as e  # noqa: E402

OUT_PDF = os.path.join(os.path.dirname(os.path.abspath(__file__)), "_ocr_scanned_sample.pdf")


def make_scanned_pdf():
    """PIL 画一张含申报表关键字段的图片并保存为无文本层 PDF。"""
    from PIL import Image, ImageDraw, ImageFont

    img = Image.new("RGB", (1240, 1754), "white")
    d = ImageDraw.Draw(img)
    font_path = r"C:\Windows\Fonts\msyh.ttc"
    title = ImageFont.truetype(font_path, 56)
    body = ImageFont.truetype(font_path, 36)
    d.text((300, 80), "科技研发项目申报表", fill="black", font=title)
    lines = [
        "项目名称：扫描件OCR实测-智慧矿山调度平台",
        "申报单位：技术创新中心",
        "项目负责人：王扫描",
        "申报日期：2026-09-21",
        "研究内容：基于视觉识别的井下设备状态巡检。",
        "预期目标：形成一套可复制的巡检识别模型。",
    ]
    y = 220
    for ln in lines:
        d.text((90, y), ln, fill="black", font=body)
        y += 90
    img.save(OUT_PDF, "PDF", resolution=150.0)
    return OUT_PDF


def main():
    path = make_scanned_pdf()
    print("sample pdf:", path, os.path.getsize(path), "bytes")
    auth = e.login()

    _, draft = e.http(
        "POST",
        e.BASE + "/rpm/project",
        headers=auth,
        data={
            "projectName": "扫描件OCR实测草稿-勿用",
            "projectKind": "OPEN_TOPIC",
            "projectCategory": "O",
            "planId": e.PLAN_OPEN,
            "leaderUserId": 1,
            "undertakingDeptId": 103,
            "openExt": {"openYear": 2026, "guideName": "扫描件OCR指南"},
        },
    )
    pid = draft.get("data")
    e.must(draft.get("code") == 200 and pid, f"draft {draft.get('code')} {draft.get('msg')}")

    oss_id = None
    try:
        with open(path, "rb") as f:
            raw = f.read()
        q = urllib.parse.urlencode({"projectId": pid, "category": "APPLY_FORM"})
        _, up = e.http_multipart(e.BASE + "/rpm/oss/upload?" + q, auth, "file", path, raw)
        oss_id = (up.get("data") or {}).get("ossId")
        e.must(up.get("code") == 200 and oss_id, f"upload {up.get('code')} {up.get('msg')}")

        _, bind = e.http("PUT", e.BASE + "/rpm/project", headers=auth,
                         data={"projectId": pid, "applyAttachmentOssIds": str(oss_id)})
        e.must(bind.get("code") == 200, f"bind {bind.get('code')}")

        _, task = e.http("POST", e.BASE + f"/rpm/project/applyForm/parseTask?projectId={pid}&ossId={oss_id}", headers=auth)
        tid = (task.get("data") or {}).get("taskId")
        e.must(task.get("code") == 200 and tid, f"parseTask submit {task.get('code')} {task.get('msg')}")

        final = {}
        for _ in range(120):
            time.sleep(2)
            _, qst = e.http("GET", e.BASE + f"/rpm/project/applyForm/parseTask/{tid}", headers=auth)
            final = qst.get("data") or {}
            st = final.get("status")
            if st in ("SUCCEEDED", "SUCCESS", "FAILED", "CANCELLED"):
                break
            print("poll", st, final.get("stage"), final.get("progress"))
        rv = final.get("resultVo") or {}
        filled = [k for k, v in rv.items() if v not in (None, "", [], {})] if isinstance(rv, dict) else []
        print("final:", final.get("status"), "stage:", final.get("stage"),
              "viaOcr:", final.get("viaOcr"), "elapsedMs:", final.get("elapsedMs"),
              "fields:", len(filled), "fail:", final.get("failMsg"))
        print("projectName recognized:", rv.get("projectName") if isinstance(rv, dict) else None)
        e.must(final.get("status") in ("SUCCEEDED", "SUCCESS"), f"scanned pdf parse status={final.get('status')} fail={final.get('failMsg')}")
        e.must(final.get("viaOcr") in (True, "true", 1), f"viaOcr 应为 true, got {final.get('viaOcr')}")
        e.must(len(filled) > 0, "scanned pdf fields")
        print("SCANNED OCR PASS")
    finally:
        if oss_id:
            e.http("DELETE", e.BASE + f"/resource/oss/{oss_id}", headers=auth)
        e.http("DELETE", e.BASE + f"/rpm/project/{pid}", headers=auth)
        if os.path.isfile(OUT_PDF):
            os.remove(OUT_PDF)


if __name__ == "__main__":
    main()
