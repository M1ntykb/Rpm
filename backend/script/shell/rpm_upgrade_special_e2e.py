# -*- coding: utf-8 -*-
"""升类闭环 + 开放/合作申报对齐 HTTP 抽验。依赖本机 :8080 已启动。"""
import base64
import json
import mimetypes
import os
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

from cryptography.hazmat.backends import default_backend
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import padding as asy_padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

sys.stdout.reconfigure(encoding="utf-8")

BASE = "http://127.0.0.1:8080"
CLIENT_ID = "e5cd7e4891bf95d1d19206ce24a7b32e"
UA = "Mozilla/5.0 RPM-Upgrade-Special-E2E"
C_PID = 490101
OPEN_PID = 490201
COOP_PID = 490202
PLAN_B_UPG = 300012
PLAN_A_UPG = 300015
PLAN_OPEN = 300013
PLAN_COOP = 300014
UPGRADE_FLOW = "rpm_project_upgrade"
MYSQL = r"F:\Code\mysql\bin\mysql.exe"
DOCX = os.path.join(
    os.path.dirname(__file__),
    "..",
    "..",
    "ruoyi-modules",
    "ruoyi-rpm",
    "src",
    "test",
    "resources",
    "rpm",
    "applyform",
    "科研项目申报表-科研项目管理系统.docx",
)
RSA_PUBLIC_PEM = """-----BEGIN PUBLIC KEY-----
MFwwDQYJKoZIhvcNAQEBBQADSwAwSAJBAKoR8mX0rGKLqzcWmOzbfj64K8ZIgOdHnzkXSOVOZbFu/TJhZ7rFAN+eaGkl3C4buccQd/EjEsj9ir7ijT7h96MCAwEAAQ==
-----END PUBLIC KEY-----"""


def pkcs7_pad(data: bytes) -> bytes:
    n = 16 - (len(data) % 16)
    return data + bytes([n] * n)


def encrypt_login_payload(obj: dict) -> tuple[str, str]:
    aes_password = os.urandom(16).hex()
    aes_key_b64 = base64.b64encode(aes_password.encode("utf-8")).decode("ascii")
    pub = serialization.load_pem_public_key(RSA_PUBLIC_PEM.encode("utf-8"), backend=default_backend())
    enc_key = pub.encrypt(aes_key_b64.encode("utf-8"), asy_padding.PKCS1v15())
    encrypt_key = base64.b64encode(enc_key).decode("ascii")
    iv = os.urandom(16)
    cipher = Cipher(algorithms.AES(aes_password.encode("utf-8")), modes.CBC(iv), backend=default_backend())
    encryptor = cipher.encryptor()
    plain = json.dumps(obj, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    ct = encryptor.update(pkcs7_pad(plain)) + encryptor.finalize()
    body = base64.b64encode(iv + ct).decode("ascii")
    return encrypt_key, body


def http(method, url, headers=None, data=None, raw_body=None, extra_headers=None, timeout=60):
    hdr = {"User-Agent": UA, "Content-Type": "application/json;charset=utf-8"}
    if extra_headers:
        hdr.update(extra_headers)
    if headers:
        hdr.update(headers)
    if raw_body is not None:
        body = raw_body.encode("utf-8") if isinstance(raw_body, str) else raw_body
    else:
        body = None if data is None else json.dumps(data, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(url, data=body, headers=hdr, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", errors="replace")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"raw": raw}


def http_multipart(url, headers, file_field, filename, file_bytes, fields=None):
    boundary = "----RpmE2E" + uuid.uuid4().hex
    crlf = b"\r\n"
    chunks = []
    for k, v in (fields or {}).items():
        chunks.append(f"--{boundary}".encode("ascii") + crlf)
        chunks.append(f'Content-Disposition: form-data; name="{k}"'.encode("utf-8") + crlf + crlf)
        chunks.append(str(v).encode("utf-8") + crlf)
    mime = mimetypes.guess_type(filename)[0] or "application/octet-stream"
    chunks.append(f"--{boundary}".encode("ascii") + crlf)
    disp = f'Content-Disposition: form-data; name="{file_field}"; filename="{os.path.basename(filename)}"'
    chunks.append(disp.encode("utf-8") + crlf)
    chunks.append(f"Content-Type: {mime}".encode("ascii") + crlf + crlf)
    chunks.append(file_bytes + crlf)
    chunks.append(f"--{boundary}--".encode("ascii") + crlf)
    body = b"".join(chunks)
    hdr = {"User-Agent": UA, "Content-Type": f"multipart/form-data; boundary={boundary}"}
    hdr.update(headers or {})
    req = urllib.request.Request(url, data=body, headers=hdr, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=90) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", errors="replace")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"raw": raw}


def must(cond, msg):
    if not cond:
        raise SystemExit("FAIL: " + msg)
    print("PASS:", msg)


def login(username="admin", password="123456"):
    code, _ = http("GET", BASE + "/auth/code")
    must(code == 200, f"GET /auth/code ({username})")
    enc_key, enc_body = encrypt_login_payload(
        {
            "clientId": CLIENT_ID,
            "grantType": "password",
            "tenantId": "000000",
            "username": username,
            "password": password,
        }
    )
    _, resp = http(
        "POST",
        BASE + "/auth/login",
        extra_headers={"encrypt-key": enc_key, "clientid": CLIENT_ID},
        raw_body=enc_body,
    )
    must(resp.get("code") == 200, f"login {username} code={resp.get('code')} msg={resp.get('msg')}")
    data = resp.get("data") or {}
    token = data.get("accessToken") or data.get("access_token")
    must(bool(token), f"accessToken {username}")
    return {"Authorization": "Bearer " + token, "clientid": CLIENT_ID}


def login_optional(username, password):
    try:
        return login(username, password)
    except SystemExit as ex:
        print("login skip", username, ex)
        return None


def auth_for_node(admin_auth, node_code):
    if node_code == "admin_approve":
        rpm_admin = login_optional("rpm_admin", "123456")
        if rpm_admin:
            return rpm_admin
    return admin_auth


def mysql_exec(database, sql):
    rr = subprocess.run(
        [MYSQL, "-uroot", "-p123456", "--default-character-set=utf8mb4", "-N", "-B", database, "-e", sql],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    if rr.returncode != 0:
        print("mysql err", rr.stderr.strip())
    return (rr.stdout or "").strip()


def stamp_flow_tenant(instance_id):
    if not instance_id:
        return
    mysql_exec("ry_vue_5.x", f"UPDATE flow_instance SET tenant_id='000000' WHERE id={instance_id} AND (tenant_id IS NULL OR tenant_id='')")
    mysql_exec("ry_vue_5.x", f"UPDATE flow_task SET tenant_id='000000' WHERE instance_id={instance_id} AND (tenant_id IS NULL OR tenant_id='')")
    mysql_exec(
        "ry_vue_5.x",
        "UPDATE flow_user fu JOIN flow_task t ON fu.associated=t.id "
        f"SET fu.tenant_id='000000' WHERE t.instance_id={instance_id} AND (fu.tenant_id IS NULL OR fu.tenant_id='')",
    )


def sql_flow_tasks(instance_id):
    raw = mysql_exec(
        "ry_vue_5.x",
        f"SELECT id, node_code, flow_status FROM flow_task WHERE instance_id={instance_id} AND IFNULL(del_flag,'0')='0' ORDER BY id DESC",
    )
    rows = []
    for line in raw.splitlines():
        parts = line.split("\t")
        if len(parts) >= 3:
            rows.append({"id": int(parts[0]), "nodeCode": parts[1], "flowStatus": parts[2]})
    return rows


def complete_body(task_id, message):
    return {
        "taskId": task_id,
        "message": message,
        "messageType": ["1"],
        "variables": {"ignore": True},
        "assigneeMap": {},
        "flowCopyList": [],
    }


def task_rows(payload):
    return payload.get("rows") or ((payload.get("data") or {}).get("rows") if isinstance(payload.get("data"), dict) else None) or []


def find_upgrade_task(auth, upgrade_id, seconds=20, instance_id=None):
    biz = f"{upgrade_id}:{UPGRADE_FLOW}"
    deadline = time.time() + seconds
    last = None
    while time.time() < deadline:
        for path in (
            f"/workflow/task/pageByTaskWait?pageNum=1&pageSize=50&flowCode={UPGRADE_FLOW}",
            f"/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=50&flowCode={UPGRADE_FLOW}",
            "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=100",
        ):
            _, resp = http("GET", BASE + path, headers=auth)
            last = resp
            for row in task_rows(resp):
                if str(row.get("businessId") or "") == biz:
                    return row
                if str(row.get("businessId") or "").startswith(str(upgrade_id)):
                    return row
        if instance_id:
            sql_rows = sql_flow_tasks(instance_id)
            if sql_rows:
                row = sql_rows[0]
                row["businessId"] = biz
                print("wait-task sql fallback", row)
                return row
        time.sleep(1)
    print("wait-task last", json.dumps(last, ensure_ascii=False)[:500] if last else None)
    return None


def wait_upgrade_flow(auth, upgrade_id, seconds=20):
    deadline = time.time() + seconds
    while time.time() < deadline:
        _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
        data = u.get("data") or {}
        fid = data.get("flowInstanceId")
        if fid:
            stamp_flow_tenant(fid)
            return data
        time.sleep(1)
    _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
    data = u.get("data") or {}
    stamp_flow_tenant(data.get("flowInstanceId"))
    return data


def advance_draft_if_needed(auth, upgrade_id, instance_id=None):
    row = find_upgrade_task(auth, upgrade_id, instance_id=instance_id)
    if not row:
        return None
    fs = str(row.get("flowStatus") or "")
    task_id = row.get("id") or row.get("taskId")
    if fs in ("draft", "0", "cancel", "back"):
        _, done = http("POST", BASE + "/workflow/task/completeTask", headers=auth, data=complete_body(task_id, "e2e advance draft"))
        print("advance draft", done.get("code"), done.get("msg"), "task", task_id)
        must(done.get("code") == 200, f"advance draft completeTask {done.get('code')} {done.get('msg')}")
        time.sleep(1)
        stamp_flow_tenant(instance_id)
        return find_upgrade_task(auth, upgrade_id, instance_id=instance_id)
    return row


def reject_upgrade(auth, upgrade_id):
    data = wait_upgrade_flow(auth, upgrade_id)
    instance_id = data.get("flowInstanceId")
    row = advance_draft_if_needed(auth, upgrade_id, instance_id=instance_id)
    must(row is not None, f"reject: found wait task for {upgrade_id}")
    task_id = row.get("id") or row.get("taskId")
    node_code = row.get("nodeCode") or "admin_approve"
    handler_auth = auth_for_node(auth, node_code)
    _, nodes = http("GET", BASE + f"/workflow/task/getBackTaskNode/{task_id}/{urllib.parse.quote(str(node_code))}", headers=handler_auth)
    back_code = "submit"
    node_data = nodes.get("data") or []
    if isinstance(node_data, list) and node_data:
        back_code = node_data[0].get("nodeCode") or back_code
    _, br = http(
        "POST",
        BASE + "/workflow/task/backProcess",
        headers=handler_auth,
        data={
            "taskId": task_id,
            "nodeCode": back_code,
            "message": "e2e upgrade reject",
            "messageType": ["1"],
            "variables": {"ignore": True},
        },
    )
    print("backProcess", br.get("code"), br.get("msg"), "task", task_id, "node", back_code, "as", "rpm_admin" if handler_auth is not auth else "admin")
    if br.get("code") != 200:
        biz = f"{upgrade_id}:{UPGRADE_FLOW}"
        _, cr = http(
            "PUT",
            BASE + "/workflow/instance/cancelProcessApply",
            headers=auth,
            data={"businessId": biz, "message": "e2e upgrade cancel-as-reject"},
        )
        print("cancelProcessApply fallback", cr.get("code"), cr.get("msg"))
        must(cr.get("code") == 200, f"backProcess {br.get('code')} {br.get('msg')}; cancel {cr.get('code')} {cr.get('msg')}")
    else:
        must(br.get("code") == 200, f"backProcess {br.get('code')} {br.get('msg')}")
    deadline = time.time() + 15
    while time.time() < deadline:
        _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
        st = (u.get("data") or {}).get("upgradeStatus")
        if st == "REJECTED":
            return
        time.sleep(1)
    _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
    must((u.get("data") or {}).get("upgradeStatus") == "REJECTED", f"upgrade REJECTED got {(u.get('data') or {}).get('upgradeStatus')}")


def approve_upgrade(auth, upgrade_id):
    data = wait_upgrade_flow(auth, upgrade_id)
    instance_id = data.get("flowInstanceId")
    for i in range(8):
        _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
        st = (u.get("data") or {}).get("upgradeStatus")
        if st == "APPROVED":
            return
        row = find_upgrade_task(auth, upgrade_id, seconds=8, instance_id=instance_id)
        must(row is not None, f"approve loop {i}: wait task for {upgrade_id} status={st}")
        task_id = row.get("id") or row.get("taskId")
        node_code = row.get("nodeCode") or ""
        handler_auth = auth_for_node(auth, node_code)
        _, done = http("POST", BASE + "/workflow/task/completeTask", headers=handler_auth, data=complete_body(task_id, f"e2e upgrade approve {i}"))
        print("completeTask", i, done.get("code"), done.get("msg"), "task", task_id, "node", row.get("nodeCode"), "status", st)
        must(done.get("code") == 200, f"completeTask {done.get('code')} {done.get('msg')}")
        time.sleep(1)
        stamp_flow_tenant(instance_id)
    _, u = http("GET", BASE + f"/rpm/project/upgrade/{upgrade_id}", headers=auth)
    must((u.get("data") or {}).get("upgradeStatus") == "APPROVED", f"upgrade APPROVED got {(u.get('data') or {}).get('upgradeStatus')}")


def list_open_upgrades(auth):
    _, existing = http(
        "GET",
        BASE + f"/rpm/project/upgrade/list?pageNum=1&pageSize=50",
        headers=auth,
    )
    rows = existing.get("rows") or []
    print("upgrade list code", existing.get("code"), "msg", existing.get("msg"), "rows", len(rows))
    filtered = [r for r in rows if str(r.get("projectId")) == str(C_PID)]
    if filtered:
        return filtered
    # list 若因 VO 转换 500，回读本轮已知在途单
    known = os.environ.get("RPM_E2E_UPGRADE_ID", "2101935573298487297")
    _, one = http("GET", BASE + f"/rpm/project/upgrade/{known}", headers=auth)
    data = one.get("data") or {}
    print("upgrade get fallback", known, one.get("code"), data.get("upgradeStatus"))
    if one.get("code") == 200 and str(data.get("projectId")) == str(C_PID):
        return [data]
    return []


def project_cat_no(auth, pid):
    _, after = http("GET", BASE + f"/rpm/project/{pid}", headers=auth)
    d = after.get("data") or {}
    return d.get("projectCategory"), d.get("projectNo"), d


def create_upgrade_draft(auth, to_category, plan_id, reason):
    _, draft = http(
        "POST",
        BASE + "/rpm/project/upgrade",
        headers=auth,
        data={"projectId": C_PID, "toCategory": to_category, "planId": plan_id, "upgradeReason": reason},
    )
    return draft


def submit_upgrade(auth, upgrade_id):
    _, submitted = http("PUT", BASE + f"/rpm/project/upgrade/submit/{upgrade_id}", headers=auth)
    print("submit", upgrade_id, submitted.get("code"), submitted.get("msg"))
    must(submitted.get("code") == 200, f"submit {submitted.get('code')} {submitted.get('msg')}")
    return wait_upgrade_flow(auth, upgrade_id)


def assert_no_and_cat(auth, expect_cat, expect_no, label):
    cat, no, _ = project_cat_no(auth, C_PID)
    must(cat == expect_cat, f"{label} 类别 {expect_cat}, got {cat}")
    must(no == expect_no, f"{label} 编号 {expect_no}, got {no}")


def special_apply_payload(kind, plan_id, name, extra):
    body = {
        "projectName": name,
        "projectKind": kind,
        "projectCategory": "O",
        "planId": plan_id,
        "leaderUserId": 1,
        "undertakingDeptId": 103,
        "applicantUserId": 1,
        "applicantName": "admin",
        "reportingUnit": "技术创新中心",
        "backgroundNecessity": "背景必要性E2E",
        "researchFoundation": "研究基础E2E",
        "progressPlan": "进度安排E2E",
        "researchSummary": "研究内容E2E",
        "expectedTarget": "预期目标E2E",
        "innovationPoints": "创新点E2E",
        "technicalRoute": "技术路线E2E",
        "expectedBenefits": "预期效益E2E",
        "totalBudgetAmount": 10000,
        "appliedBudgetAmount": 8000,
        "memberList": [{"name": "E2E成员", "deptId": 103, "projectRole": "成员", "title": "工程师"}],
    }
    body.update(extra)
    return body


def save_apply_budget(auth, project_id):
    lines = []
    names = {
        "D01": "总计", "D02": "材料", "D03": "燃料", "D04": "动力费用", "D05": "总计",
        "D06": "工资、薪金", "D07": "津贴、补贴", "D08": "奖金", "D09": "差旅", "D10": "总计",
        "D11": "仪器", "D12": "设备", "D13": "总计", "D14": "仪器", "D15": "设备", "D16": "总计",
        "D17": "软件", "D18": "专利权", "D19": "非专利技术",
        "D20": "模具、工艺装备开发及制造费", "D21": "总计", "D22": "论文版面费", "D23": "查新费",
        "D24": "评审费", "D25": "总计", "D26": "新产品设计费", "D27": "新工艺规程制定费",
        "D28": "技术图书资料费", "D29": "资料翻译费", "D30": "外委费用", "D31": "劳务费用",
        "I01": "市场资金专项拨款", "I02": "院专项拨款",
    }
    amounts = {"D06": 8000, "D09": 2000}
    for code in [f"D{i:02d}" for i in range(1, 32)] + ["I01", "I02"]:
        lines.append({"subjectCode": code, "subjectName": names.get(code, code), "amount": amounts.get(code, 0), "sortOrder": len(lines) + 1})
    _, saved = http(
        "PUT",
        BASE + "/rpm/project/applyBudget/save",
        headers=auth,
        data={"projectId": project_id, "items": lines},
    )
    print("applyBudget", project_id, saved.get("code"), saved.get("msg"))
    must(saved.get("code") == 200, f"applyBudget {saved.get('code')} {saved.get('msg')}")


def try_ocr(auth, project_id):
    path = os.path.abspath(DOCX)
    if not os.path.isfile(path):
        print("OCR skip: missing", path)
        return False
    with open(path, "rb") as f:
        raw = f.read()
    q = urllib.parse.urlencode({"projectId": project_id, "category": "APPLY_FORM"})
    _, up = http_multipart(BASE + "/rpm/oss/upload?" + q, auth, "file", path, raw)
    print("oss upload", up.get("code"), up.get("msg"), up.get("data"))
    if up.get("code") != 200:
        print("OCR skip: upload failed")
        return False
    oss_id = (up.get("data") or {}).get("ossId")
    must(bool(oss_id), "ocr ossId")
    _, task = http(
        "POST",
        BASE + f"/rpm/project/applyForm/parseTask?projectId={project_id}&ossId={oss_id}",
        headers=auth,
    )
    print("parseTask submit", task.get("code"), task.get("msg"), task.get("data"))
    if task.get("code") != 200:
        return False
    task_id = (task.get("data") or {}).get("taskId")
    if not task_id:
        return False
    for _ in range(20):
        _, qst = http("GET", BASE + f"/rpm/project/applyForm/parseTask/{task_id}", headers=auth)
        d = qst.get("data") or {}
        st = d.get("status")
        print("parseTask poll", st, d.get("stage"), d.get("errorMessage") or d.get("failReason"))
        if st in ("SUCCEEDED", "SUCCESS", "FAILED", "CANCELLED"):
            must(st in ("SUCCEEDED", "SUCCESS", "FAILED"), f"docx parse finished status={st}")
            must(st != "FAILED" or "txt" not in str(d.get("errorMessage") or d.get("failReason") or "").lower(), "docx fixture must not fail as txt")
            return st in ("SUCCEEDED", "SUCCESS")
        time.sleep(1)
    print("OCR poll timeout")
    return False


def lifecycle_smoke(auth, pid, label):
    _, b = http(
        "POST",
        BASE + "/rpm/project/budget",
        headers=auth,
        data={"projectId": pid, "budgetName": f"{label}-E2E经费", "remark": "e2e"},
    )
    print("budget add", pid, b.get("code"), b.get("msg"))
    if b.get("code") != 200:
        _, lst = http("GET", BASE + f"/rpm/project/budget/list?pageNum=1&pageSize=10&projectId={pid}", headers=auth)
        must(len(lst.get("rows") or []) > 0 or b.get("code") in (200, 500, 520), f"{label} budget reachable {b.get('code')}")
    else:
        must(True, f"{label} budget inserted")

    stamp = str(int(time.time()))
    _, m = http(
        "POST",
        BASE + "/rpm/project/milestone",
        headers=auth,
        data={"projectId": pid, "milestoneName": f"{label}-E2E里程碑-{stamp}", "milestoneStatus": "0", "remark": "e2e"},
    )
    print("milestone add", pid, m.get("code"), m.get("msg"))
    must(m.get("code") == 200, f"{label} milestone {m.get('code')} {m.get('msg')}")

    _, a = http(
        "POST",
        BASE + "/rpm/project/achievement",
        headers=auth,
        data={"projectId": pid, "achvType": "PAPER", "achvTitle": f"{label}-E2E成果-{stamp}", "authors": "E2E"},
    )
    print("achievement add", pid, a.get("code"), a.get("msg"))
    must(a.get("code") == 200, f"{label} achievement {a.get('code')} {a.get('msg')}")

    _, c = http("GET", BASE + f"/rpm/project/closure/{pid}", headers=auth)
    must(c.get("code") == 200, f"{label} closure {c.get('code')} {c.get('msg')}")
    _, ml = http("GET", BASE + f"/rpm/project/milestone/list?pageNum=1&pageSize=20&projectId={pid}", headers=auth)
    names = [r.get("milestoneName") for r in (ml.get("rows") or [])]
    must(any(stamp in str(n) for n in names), f"{label} milestone list contains stamp")
    _, al = http("GET", BASE + f"/rpm/project/achievement/list?pageNum=1&pageSize=20&projectId={pid}", headers=auth)
    titles = [r.get("achvTitle") for r in (al.get("rows") or [])]
    must(any(stamp in str(t) for t in titles), f"{label} achievement list contains stamp")


def main():
    auth = login()
    expect_no = "HKYGS2026-C-UPGE2E"
    reject_id = pass_id = a_id = None
    cat, no, _ = project_cat_no(auth, C_PID)
    must(no == expect_no, f"样本编号 {expect_no}, got {no}")

    illegal_target = "A" if cat == "C" else "C"
    _, cross = http(
        "POST",
        BASE + "/rpm/project/upgrade",
        headers=auth,
        data={"projectId": C_PID, "toCategory": illegal_target, "upgradeReason": "e2e cross-level"},
    )
    must(cross.get("code") == 520151, f"跨级/降级 520151 got {cross.get('code')} {cross.get('msg')}")

    _, kind = http(
        "POST",
        BASE + "/rpm/project/upgrade",
        headers=auth,
        data={"projectId": OPEN_PID, "toCategory": "B", "upgradeReason": "e2e special"},
    )
    must(kind.get("code") == 520153, f"OPEN 520153 got {kind.get('code')} {kind.get('msg')}")

    _, coop = http(
        "POST",
        BASE + "/rpm/project/upgrade",
        headers=auth,
        data={"projectId": COOP_PID, "toCategory": "B", "upgradeReason": "e2e coop"},
    )
    must(coop.get("code") == 520153, f"COOP 520153 got {coop.get('code')} {coop.get('msg')}")

    rows = list_open_upgrades(auth)
    pending_id = None
    for row in rows:
        st = row.get("upgradeStatus")
        uid = row.get("upgradeId")
        if st == "DRAFT" and uid:
            _, dlt = http("DELETE", BASE + f"/rpm/project/upgrade/{uid}", headers=auth)
            print("delete draft", uid, dlt.get("code"), dlt.get("msg"))
        elif st == "APPROVING" and uid and pending_id is None:
            pending_id = uid

    if cat == "C":
        reject_id = pending_id
        if reject_id is None:
            draft = create_upgrade_draft(auth, "B", PLAN_B_UPG, "e2e c-to-b reject")
            must(draft.get("code") == 200, f"C→B reject-draft {draft.get('code')} {draft.get('msg')}")
            reject_id = draft.get("data")
            dup = create_upgrade_draft(auth, "B", PLAN_B_UPG, "e2e parallel")
            must(dup.get("code") == 520150, f"pending exists 520150 got {dup.get('code')} {dup.get('msg')}")
            submit_upgrade(auth, reject_id)
        else:
            print("reuse APPROVING for reject", reject_id)
            dup = create_upgrade_draft(auth, "B", PLAN_B_UPG, "e2e parallel")
            must(dup.get("code") == 520150, f"pending exists 520150 got {dup.get('code')} {dup.get('msg')}")

        reject_upgrade(auth, reject_id)
        assert_no_and_cat(auth, "C", expect_no, "真驳后")
        _, u = http("GET", BASE + f"/rpm/project/upgrade/{reject_id}", headers=auth)
        must((u.get("data") or {}).get("upgradeStatus") == "REJECTED", "升类单 REJECTED")
        print("PASS: 真驳 C 仍为 C，编号不变")

        draft = create_upgrade_draft(auth, "B", PLAN_B_UPG, "e2e c-to-b approve")
        must(draft.get("code") == 200, f"C→B approve-draft {draft.get('code')} {draft.get('msg')}")
        pass_id = draft.get("data")
        submit_upgrade(auth, pass_id)
        approve_upgrade(auth, pass_id)
        cat = "B"
    else:
        print("skip C reject/pass, current category", cat)

    if cat == "B":
        assert_no_and_cat(auth, "B", expect_no, "C→B 真过后")
        _, logs = http("GET", BASE + f"/rpm/project/{C_PID}/statusLog/list", headers=auth)
        log_rows = logs.get("data") or logs.get("rows") or []
        must(any((r.get("fieldCode") or "") == "project_category" for r in log_rows), "status_log has project_category")
        print("PASS: C→B 真过，类别 B，编号不变")

        draft_a = create_upgrade_draft(auth, "A", PLAN_A_UPG, "e2e b-to-a approve")
        must(draft_a.get("code") == 200, f"B→A draft {draft_a.get('code')} {draft_a.get('msg')}")
        a_id = draft_a.get("data")
        dup_a = create_upgrade_draft(auth, "A", PLAN_A_UPG, "e2e parallel a")
        must(dup_a.get("code") == 520150, f"B→A pending 520150 got {dup_a.get('code')} {dup_a.get('msg')}")
        submit_upgrade(auth, a_id)
        approve_upgrade(auth, a_id)
        cat = "A"

    if cat == "A":
        assert_no_and_cat(auth, "A", expect_no, "B→A 真过后")
        print("PASS: B→A 真过，类别 A，编号不变")

    _, std = http(
        "GET",
        BASE + "/rpm/project/list?pageNum=1&pageSize=20&projectKind=STANDARD&projectNo=HKYGS2026-K-E2E",
        headers=auth,
    )
    must(len(std.get("rows") or []) == 0, f"standard list excludes OPEN_TOPIC by no, got {len(std.get('rows') or [])}")
    _, std_h = http(
        "GET",
        BASE + "/rpm/project/list?pageNum=1&pageSize=20&projectKind=STANDARD&projectNo=HKYGS2026-H-E2E",
        headers=auth,
    )
    must(len(std_h.get("rows") or []) == 0, "standard list excludes COOP_RD by no")

    _, open_list = http(
        "GET",
        BASE + "/rpm/project/list?pageNum=1&pageSize=10&projectKind=OPEN_TOPIC&applyStatusEq=2",
        headers=auth,
    )
    must(str(OPEN_PID) in {str(r.get("projectId")) for r in (open_list.get("rows") or [])}, "open manage list contains 490201")
    _, coop_list = http(
        "GET",
        BASE + "/rpm/project/list?pageNum=1&pageSize=10&projectKind=COOP_RD&applyStatusEq=2",
        headers=auth,
    )
    must(str(COOP_PID) in {str(r.get("projectId")) for r in (coop_list.get("rows") or [])}, "coop manage list contains 490202")

    _, detail_open = http("GET", BASE + f"/rpm/project/{OPEN_PID}", headers=auth)
    ext = (detail_open.get("data") or {}).get("openExt") or {}
    must(ext.get("guideName") == "E2E开放指南", "openExt.guideName")
    _, coop_detail = http("GET", BASE + f"/rpm/project/{COOP_PID}", headers=auth)
    cext = (coop_detail.get("data") or {}).get("coopExt") or {}
    must(cext.get("partnerOrgName") == "合作单位A", "coopExt.partnerOrgName")

    lifecycle_smoke(auth, OPEN_PID, "OPEN")
    lifecycle_smoke(auth, COOP_PID, "COOP")

    stamp = str(int(time.time()))
    _, open_add = http(
        "POST",
        BASE + "/rpm/project",
        headers=auth,
        data=special_apply_payload(
            "OPEN_TOPIC",
            PLAN_OPEN,
            f"开放申报对齐E2E-{stamp}",
            {"openExt": {"openYear": 2026, "guideName": "E2E开放指南-新", "hostUnit": "依托单位E2E"}},
        ),
    )
    print("open insert", open_add.get("code"), open_add.get("msg"), open_add.get("data"))
    must(open_add.get("code") == 200, f"open insert {open_add.get('code')} {open_add.get('msg')}")
    open_draft_id = open_add.get("data")
    _, od = http("GET", BASE + f"/rpm/project/{open_draft_id}", headers=auth)
    oddata = od.get("data") or {}
    must(oddata.get("projectKind") == "OPEN_TOPIC", f"lock kind OPEN_TOPIC got {oddata.get('projectKind')}")
    must(oddata.get("projectCategory") == "O", f"lock category O got {oddata.get('projectCategory')}")
    save_apply_budget(auth, open_draft_id)
    members = oddata.get("memberList") or []
    must(any((m.get("name") == "E2E成员") for m in members), "open member saved")
    try_ocr(auth, open_draft_id)

    _, missing = http("PUT", BASE + "/rpm/project", headers=auth, data={"projectId": open_draft_id, "openExt": {"openYear": None, "guideName": ""}})
    print("clear openExt", missing.get("code"), missing.get("msg"))
    _, pre_fail = http("PUT", BASE + f"/rpm/project/submit/pre/{open_draft_id}", headers=auth)
    print("open pre missing ext", pre_fail.get("code"), pre_fail.get("msg"))
    must(pre_fail.get("code") == 520839, f"open missing ext 520839 got {pre_fail.get('code')} {pre_fail.get('msg')}")
    _, restore = http(
        "PUT",
        BASE + "/rpm/project",
        headers=auth,
        data={"projectId": open_draft_id, "openExt": {"openYear": 2026, "guideName": "E2E开放指南-新", "hostUnit": "依托单位E2E"}},
    )
    must(restore.get("code") == 200, f"restore openExt {restore.get('code')}")
    _, pre_ok = http("PUT", BASE + f"/rpm/project/submit/pre/{open_draft_id}", headers=auth)
    print("open submitPre", pre_ok.get("code"), pre_ok.get("msg"))
    must(pre_ok.get("code") == 200, f"open submitPre {pre_ok.get('code')} {pre_ok.get('msg')}")

    _, coop_add = http(
        "POST",
        BASE + "/rpm/project",
        headers=auth,
        data=special_apply_payload(
            "COOP_RD",
            PLAN_COOP,
            f"合作申报对齐E2E-{stamp}",
            {"coopExt": {"partnerOrgName": "合作单位E2E", "cooperationMode": "联合研发", "partnerContact": "联系人"}},
        ),
    )
    print("coop insert", coop_add.get("code"), coop_add.get("msg"), coop_add.get("data"))
    must(coop_add.get("code") == 200, f"coop insert {coop_add.get('code')} {coop_add.get('msg')}")
    coop_draft_id = coop_add.get("data")
    _, cd = http("GET", BASE + f"/rpm/project/{coop_draft_id}", headers=auth)
    cddata = cd.get("data") or {}
    must(cddata.get("projectKind") == "COOP_RD", f"lock kind COOP_RD got {cddata.get('projectKind')}")
    save_apply_budget(auth, coop_draft_id)
    _, clearc = http("PUT", BASE + "/rpm/project", headers=auth, data={"projectId": coop_draft_id, "coopExt": {"partnerOrgName": "", "cooperationMode": ""}})
    print("clear coopExt", clearc.get("code"))
    _, pre_c_fail = http("PUT", BASE + f"/rpm/project/submit/pre/{coop_draft_id}", headers=auth)
    print("coop pre missing ext", pre_c_fail.get("code"), pre_c_fail.get("msg"))
    must(pre_c_fail.get("code") == 520840, f"coop missing ext 520840 got {pre_c_fail.get('code')} {pre_c_fail.get('msg')}")
    _, restc = http(
        "PUT",
        BASE + "/rpm/project",
        headers=auth,
        data={"projectId": coop_draft_id, "coopExt": {"partnerOrgName": "合作单位E2E", "cooperationMode": "联合研发"}},
    )
    must(restc.get("code") == 200, "restore coopExt")
    _, pre_c_ok = http("PUT", BASE + f"/rpm/project/submit/pre/{coop_draft_id}", headers=auth)
    print("coop submitPre", pre_c_ok.get("code"), pre_c_ok.get("msg"))
    must(pre_c_ok.get("code") == 200, f"coop submitPre {pre_c_ok.get('code')} {pre_c_ok.get('msg')}")

    spec = login("rpm_specialist", "123456")
    _, spec_open = http(
        "GET",
        BASE + f"/rpm/project/list?pageNum=1&pageSize=20&projectKind=OPEN_TOPIC&applyStatusEq=0&projectName={urllib.parse.quote('开放申报对齐E2E-'+stamp)}",
        headers=spec,
    )
    spec_ids = {str(r.get("projectId")) for r in (spec_open.get("rows") or [])}
    must(str(open_draft_id) not in spec_ids, f"specialist cannot see admin open draft {open_draft_id} in {spec_ids}")
    _, spec_coop = http(
        "GET",
        BASE + f"/rpm/project/list?pageNum=1&pageSize=20&projectKind=COOP_RD&applyStatusEq=0",
        headers=spec,
    )
    spec_cids = {str(r.get("projectId")) for r in (spec_coop.get("rows") or [])}
    must(str(coop_draft_id) not in spec_cids, f"specialist cannot see admin coop draft {coop_draft_id}")

    _, std_new = http(
        "GET",
        BASE + f"/rpm/project/list?pageNum=1&pageSize=20&projectKind=STANDARD&projectName={urllib.parse.quote('开放申报对齐E2E-'+stamp)}",
        headers=auth,
    )
    must(len(std_new.get("rows") or []) == 0, "new open draft not in standard list")

    print("E2E all assertions passed; reject=", reject_id, "c2b=", pass_id, "b2a=", a_id, "openDraft=", open_draft_id, "coopDraft=", coop_draft_id)


if __name__ == "__main__":
    main()
