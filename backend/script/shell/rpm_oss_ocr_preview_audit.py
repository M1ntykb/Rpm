# -*- coding: utf-8 -*-
"""OCR 识别 + 附件预览 全量检测（本机 :8080）。

覆盖：
1. OSS 配置：minio/image 切到远端 172.16.17.102:9994（本机 9000 未启动），经 API 刷新 Redis 缓存；
2. 上传：/rpm/oss/upload（项目路径）与 /resource/oss/upload（系统）；
3. OCR：/rpm/project/applyForm/parseTask 提交-轮询-结果 + accuracyStats；
4. 预览矩阵：native-image / content-text / docx-preview / native-pdf / office-pdf / as-pdf / download / content(签名URL) / listByIds；
5. 业务挂载面：项目材料列表。
结束清理本轮测试上传的对象。
"""
import base64
import json
import os
import sys
import time
import urllib.parse

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.stdout.reconfigure(encoding="utf-8")

import rpm_upgrade_special_e2e as e  # noqa: E402

REMOTE_ENDPOINT = "172.16.17.102:9994"
REMOTE_BUCKET = "cxzx-project-manage"
REMOTE_AK = "minio"
REMOTE_SK = "Hky_2103_minio"
LOCAL_ENDPOINT = "127.0.0.1:9000"
LOCAL_AK = "M1nt031019"
LOCAL_SK = "M1nt031019"
FAILOVER_JSON = json.dumps(
    {"failover": {"endpoint": REMOTE_ENDPOINT, "accessKey": REMOTE_AK, "secretKey": REMOTE_SK,
                  "bucketName": REMOTE_BUCKET, "isHttps": "N"}},
    ensure_ascii=False,
)

LEGACY_PDF = 2077772277045202946   # rpm/.../科研项目申报表(1).pdf
LEGACY_DOCX = 2077772276789350402  # rpm/.../科研项目申报表(1).docx
LEGACY_DOC = 2084889438561738753   # 2026/08/05/*.doc
LEGACY_JPG = 2077661714243883009   # users/000000/.../头像.jpg

PNG_BYTES = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
)

RESULTS = []


def check(name, cond, detail=""):
    RESULTS.append((name, bool(cond), detail))
    print(("PASS" if cond else "FAIL"), name, ("| " + str(detail)[:200] if detail else ""))


def main():
    auth = e.login()
    pid = e.OPEN_PID  # 490201 在研开放课题

    # ---------- 1. OSS 配置：主端本机 + ext1 故障转移远端 ----------
    _, cfg = e.http("GET", e.BASE + "/resource/oss/config/list?pageNum=1&pageSize=20", headers=auth)
    rows = cfg.get("rows") or []
    check("oss.config.list", cfg.get("code") == 200 and len(rows) >= 2, f"rows={len(rows)}")
    by_key = {r.get("configKey"): r for r in rows}
    for key in ("minio", "image"):
        cur = by_key.get(key)
        if not cur:
            check(f"oss.config.{key}.exists", False, "missing")
            continue
        body = {
            "ossConfigId": cur.get("ossConfigId"),
            "configKey": key,
            "accessKey": LOCAL_AK,
            "secretKey": LOCAL_SK,
            "bucketName": REMOTE_BUCKET,
            "prefix": "image" if key == "image" else "",
            "endpoint": LOCAL_ENDPOINT,
            "domain": "",
            "isHttps": "N",
            "status": cur.get("status"),
            "region": "",
            "accessPolicy": "1",
            "ext1": FAILOVER_JSON,
            "remark": "RPM 本机 MinIO 主端 + 远端故障转移",
        }
        _, up = e.http("PUT", e.BASE + "/resource/oss/config", headers=auth, data=body)
        check(f"oss.config.{key}.switch", up.get("code") == 200, f"{up.get('code')} {up.get('msg')}")
    _, cfg2 = e.http("GET", e.BASE + "/resource/oss/config/list?pageNum=1&pageSize=20", headers=auth)
    m = {r.get("configKey"): r for r in (cfg2.get("rows") or [])}.get("minio") or {}
    check("oss.config.minio.primary-local", m.get("endpoint") == LOCAL_ENDPOINT, m.get("endpoint"))
    check("oss.config.minio.failover-remote", REMOTE_ENDPOINT in str(m.get("ext1")), str(m.get("ext1"))[:80])

    # ---------- 2. 上传 ----------
    docx_path = os.path.abspath(e.DOCX)
    with open(docx_path, "rb") as f:
        docx_raw = f.read()
    q = urllib.parse.urlencode({"projectId": pid, "category": "APPLY_FORM"})
    _, up_docx = e.http_multipart(e.BASE + "/rpm/oss/upload?" + q, auth, "file", docx_path, docx_raw)
    oss_docx = (up_docx.get("data") or {}).get("ossId")
    check("upload.rpm.docx", up_docx.get("code") == 200 and oss_docx, f"{up_docx.get('code')} {up_docx.get('msg')} ossId={oss_docx}")

    _, up_png = e.http_multipart(e.BASE + "/resource/oss/upload", auth, "file", "audit-1x1.png", PNG_BYTES)
    oss_png = (up_png.get("data") or {}).get("ossId")
    check("upload.sys.png", up_png.get("code") == 200 and oss_png, f"{up_png.get('code')} {up_png.get('msg')} ossId={oss_png}")

    txt_raw = "OCR审计文本附件\n第二行".encode("utf-8")
    _, up_txt = e.http_multipart(e.BASE + "/resource/oss/upload", auth, "file", "audit-note.txt", txt_raw)
    oss_txt = (up_txt.get("data") or {}).get("ossId")
    check("upload.sys.txt", up_txt.get("code") == 200 and oss_txt, f"{up_txt.get('code')} ossId={oss_txt}")

    new_ids = [x for x in (oss_docx, oss_png, oss_txt) if x]

    # ---------- 3. OCR parseTask（需草稿状态项目） ----------
    ocr_pid = None
    _, draft = e.http(
        "POST",
        e.BASE + "/rpm/project",
        headers=auth,
        data={
            "projectName": "OCR审计草稿-勿用",
            "projectKind": "OPEN_TOPIC",
            "projectCategory": "O",
            "planId": e.PLAN_OPEN,
            "leaderUserId": 1,
            "undertakingDeptId": 103,
            "openExt": {"openYear": 2026, "guideName": "OCR审计指南"},
        },
    )
    ocr_pid = draft.get("data")
    check("ocr.draft.create", draft.get("code") == 200 and ocr_pid, f"{draft.get('code')} {draft.get('msg')} id={ocr_pid}")

    oss_docx_ocr = None
    if ocr_pid and os.path.isfile(os.path.abspath(e.DOCX)):
        docx_path2 = os.path.abspath(e.DOCX)
        with open(docx_path2, "rb") as f:
            raw2 = f.read()
        q2 = urllib.parse.urlencode({"projectId": ocr_pid, "category": "APPLY_FORM"})
        _, up2 = e.http_multipart(e.BASE + "/rpm/oss/upload?" + q2, auth, "file", docx_path2, raw2)
        oss_docx_ocr = (up2.get("data") or {}).get("ossId")
        check("ocr.draft.upload", up2.get("code") == 200 and oss_docx_ocr, f"{up2.get('code')} {up2.get('msg')}")
        if oss_docx_ocr:
            new_ids.append(oss_docx_ocr)
            _, bind = e.http(
                "PUT",
                e.BASE + "/rpm/project",
                headers=auth,
                data={"projectId": ocr_pid, "applyAttachmentOssIds": str(oss_docx_ocr)},
            )
            check("ocr.draft.bindAttachment", bind.get("code") == 200, f"{bind.get('code')} {bind.get('msg')}")

    if ocr_pid and oss_docx_ocr:
        _, task = e.http("POST", e.BASE + f"/rpm/project/applyForm/parseTask?projectId={ocr_pid}&ossId={oss_docx_ocr}", headers=auth)
        task_id = (task.get("data") or {}).get("taskId")
        check("ocr.parseTask.submit", task.get("code") == 200 and task_id, f"{task.get('code')} {task.get('msg')}")
        final = {}
        if task_id:
            for _ in range(40):
                time.sleep(1.5)
                _, qst = e.http("GET", e.BASE + f"/rpm/project/applyForm/parseTask/{task_id}", headers=auth)
                final = qst.get("data") or {}
                if final.get("status") in ("SUCCEEDED", "SUCCESS", "FAILED", "CANCELLED"):
                    break
            check("ocr.parseTask.done", final.get("status") in ("SUCCEEDED", "SUCCESS"),
                  f"status={final.get('status')} stage={final.get('stage')} err={final.get('errorMessage') or final.get('failReason')}")
            parsed = final.get("resultVo") or {}
            fields = parsed if isinstance(parsed, dict) else {}
            filled = [k for k, v in fields.items() if v not in (None, "", [], {})]
            check("ocr.parseTask.fields", len(filled) > 0, f"fields={len(filled)} sample={filled[:6]}")
            check("ocr.parseTask.viaOcrKnown", final.get("viaOcr") in (True, False), f"viaOcr={final.get('viaOcr')} elapsedMs={final.get('elapsedMs')}")
        _, act = e.http("GET", e.BASE + f"/rpm/project/applyForm/parseTask/active?projectId={ocr_pid}", headers=auth)
        check("ocr.parseTask.active", act.get("code") == 200, f"active={len(act.get('data') or [])}")
        _, acc = e.http("GET", e.BASE + f"/rpm/project/applyForm/accuracyStats?projectId={ocr_pid}", headers=auth)
        check("ocr.accuracyStats", acc.get("code") == 200, json.dumps(acc.get("data"), ensure_ascii=False)[:120])
    else:
        check("ocr.parseTask.submit", False, "skip: draft or upload failed")

    # ---------- 4. 预览矩阵 ----------
    def preview(oss_id, label, expect_mode=None):
        _, pv = e.http("GET", e.BASE + f"/resource/oss/preview/{oss_id}", headers=auth)
        d = pv.get("data") or {}
        mode = d.get("previewMode")
        ok = pv.get("code") == 200 and (expect_mode is None or mode == expect_mode)
        check(f"preview.{label}", ok, f"mode={mode} hint={d.get('previewHint')}")
        return d

    if oss_docx:
        d = preview(oss_docx, "new.docx")
        check("preview.new.docx.mode", d.get("previewMode") in ("docx-preview", "office-pdf"), d.get("previewMode"))
    if oss_png:
        d = preview(oss_png, "new.png", "native-image")
        native = d.get("nativeUrl") or ""
        if native:
            url = native if native.startswith("http") else e.BASE + native
            import urllib.request as ureq
            try:
                with ureq.urlopen(ureq.Request(url, headers={"User-Agent": "audit"}), timeout=15) as resp:
                    body = resp.read()
                check("preview.png.contentUrl", resp.status == 200 and len(body) > 0, f"http={resp.status} bytes={len(body)}")
            except Exception as ex:
                check("preview.png.contentUrl", False, str(ex)[:160])
    if oss_txt:
        d = preview(oss_txt, "new.txt")
        check("preview.txt.content", bool(d.get("content") or d.get("previewMode") in ("content-text", "content-html")), d.get("previewMode"))

    preview(LEGACY_PDF, "legacy.pdf", "native-pdf")
    d_ldocx = preview(LEGACY_DOCX, "legacy.docx")
    check("preview.legacy.docx.mode", d_ldocx.get("previewMode") in ("docx-preview", "office-pdf"), d_ldocx.get("previewMode"))
    d_doc = preview(LEGACY_DOC, "legacy.doc")
    preview(LEGACY_JPG, "legacy.jpg", "native-image")

    import urllib.request as ureq

    def raw_download(oss_id, label, magic=None):
        try:
            req = ureq.Request(e.BASE + f"/resource/oss/download/{oss_id}", headers={**auth, "User-Agent": "audit"})
            with ureq.urlopen(req, timeout=60) as resp:
                body = resp.read()
            ok = resp.status == 200 and len(body) > 0 and (magic is None or body[:4].startswith(magic))
            check(f"download.{label}", ok, f"http={resp.status} bytes={len(body)} head={body[:4]!r}")
        except Exception as ex:
            check(f"download.{label}", False, str(ex)[:160])

    if oss_docx:
        raw_download(oss_docx, "new.docx", b"PK")
    raw_download(LEGACY_PDF, "legacy.pdf.remote-object", b"%PDF")
    # 历史头像行后缀为 .jpg 但实际内容可能是 PNG，属于存量数据问题，下载可用即可
    raw_download(LEGACY_JPG, "legacy.jpg.remote-object")

    if oss_docx:
        try:
            req = ureq.Request(e.BASE + f"/resource/oss/preview/as-pdf/{oss_docx}", headers={**auth, "User-Agent": "audit"})
            with ureq.urlopen(req, timeout=120) as resp:
                body = resp.read()
            if body.startswith(b"%PDF"):
                check("preview.as-pdf.new.docx", True, f"http={resp.status} bytes={len(body)}")
            else:
                check("preview.as-pdf.new.docx", False, f"http={resp.status} body={body[:200]!r}")
        except Exception as ex:
            check("preview.as-pdf.new.docx", False, str(ex)[:160])

    if new_ids:
        _, li = e.http("GET", e.BASE + "/resource/oss/listByIds/" + ",".join(new_ids), headers=auth)
        check("oss.listByIds", li.get("code") == 200 and len(li.get("data") or []) == len(new_ids), f"got={len(li.get('data') or [])}")

    # ---------- 5. 业务挂载面 ----------
    _, pf = e.http("GET", e.BASE + f"/rpm/project/file/list?pageNum=1&pageSize=10&projectId={pid}", headers=auth)
    check("biz.projectFile.list", pf.get("code") == 200, f"rows={len(pf.get('rows') or [])}")

    # ---------- 5b. PDF OCR 引擎探测（存量扫描版申报表；非阻断，结果只上报） ----------
    pdf_pid = None
    try:
        _, draft2 = e.http(
            "POST",
            e.BASE + "/rpm/project",
            headers=auth,
            data={
                "projectName": "OCR审计PDF草稿-勿用",
                "projectKind": "OPEN_TOPIC",
                "projectCategory": "O",
                "planId": e.PLAN_OPEN,
                "leaderUserId": 1,
                "undertakingDeptId": 103,
                "openExt": {"openYear": 2026, "guideName": "OCR审计指南"},
            },
        )
        pdf_pid = draft2.get("data")
        if pdf_pid:
            _, bind2 = e.http("PUT", e.BASE + "/rpm/project", headers=auth,
                              data={"projectId": pdf_pid, "applyAttachmentOssIds": str(LEGACY_PDF)})
            _, task2 = e.http("POST", e.BASE + f"/rpm/project/applyForm/parseTask?projectId={pdf_pid}&ossId={LEGACY_PDF}", headers=auth)
            tid2 = (task2.get("data") or {}).get("taskId")
            st2 = None
            if task2.get("code") == 200 and tid2:
                for _ in range(60):
                    time.sleep(1.5)
                    _, q2 = e.http("GET", e.BASE + f"/rpm/project/applyForm/parseTask/{tid2}", headers=auth)
                    d2 = q2.get("data") or {}
                    st2 = d2.get("status")
                    if st2 in ("SUCCEEDED", "SUCCESS", "FAILED", "CANCELLED"):
                        rv = d2.get("resultVo") or {}
                        filled = [k for k, v in rv.items() if v not in (None, "", [], {})] if isinstance(rv, dict) else []
                        print(f"INFO ocr.legacyPdf status={st2} viaOcr={d2.get('viaOcr')} elapsedMs={d2.get('elapsedMs')} fields={len(filled)} fail={d2.get('failMsg')}")
                        break
                else:
                    print("INFO ocr.legacyPdf timeout(90s)")
            else:
                print(f"INFO ocr.legacyPdf submit {task2.get('code')} {task2.get('msg')}")
    except Exception as ex:
        print("INFO ocr.legacyPdf exception", str(ex)[:160])
    finally:
        if pdf_pid:
            e.http("DELETE", e.BASE + f"/rpm/project/{pdf_pid}", headers=auth)

    # ---------- 6. 清理测试上传 ----------
    for oid in new_ids:
        _, dl = e.http("DELETE", e.BASE + f"/resource/oss/{oid}", headers=auth)
        check(f"cleanup.{oid}", dl.get("code") == 200, dl.get("msg"))
    if ocr_pid:
        _, dp = e.http("DELETE", e.BASE + f"/rpm/project/{ocr_pid}", headers=auth)
        check("cleanup.ocr.draft", dp.get("code") == 200, f"{dp.get('code')} {dp.get('msg')}")

    total = len(RESULTS)
    passed = sum(1 for _, ok, _ in RESULTS if ok)
    print(f"\n==== OCR/Preview audit: {passed}/{total} PASS ====")
    for name, ok, detail in RESULTS:
        if not ok:
            print("FAILED:", name, "|", detail)
    if passed != total:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
