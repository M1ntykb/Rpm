# -*- coding: utf-8 -*-
"""API + DB acceptance for user multi-org membership (dev only).

Covers handoff §4 automated parts:
  1) Save primary + secondary → sys_user_dept rows
  2) GET user detail exposes secondaryDeptIds / deptIds
  3) list/dept/{secondaryId} includes the user
  4) Re-login getInfo.user.deptIds contains primary + secondary
  5) Optional: dept leaderIds multi-select → is_leader=Y
  6) Restore original secondary (cleanup)

Usage:
  python docs/superpowers/sql/accept_sys_user_dept_multi_org.py
  python docs/superpowers/sql/accept_sys_user_dept_multi_org.py --keep-secondary
  python docs/superpowers/sql/accept_sys_user_dept_multi_org.py --base http://127.0.0.1:8080 --user rpm_specialist
"""
from __future__ import annotations

import argparse
import base64
import json
import secrets
import string
import sys
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

try:
    import pymysql
except ImportError:
    import subprocess

    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "cryptography", "-q"])
    import pymysql

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.primitives.padding import PKCS7

CLIENT_ID = "e5cd7e4891bf95d1d19206ce24a7b32e"
PUB_PEM = """-----BEGIN PUBLIC KEY-----
MFwwDQYJKoZIhvcNAQEBBQADSwAwSAJBAKoR8mX0rGKLqzcWmOzbfj64K8ZIgOdHnzkXSOVOZbFu/TJhZ7rFAN+eaGkl3C4buccQd/EjEsj9ir7ijT7h96MCAwEAAQ==
-----END PUBLIC KEY-----"""

ROOT = Path(__file__).resolve().parents[3]
DEFAULT_DB = {
    "host": "127.0.0.1",
    "port": 3306,
    "user": "root",
    "password": "123456",
    "database": "ry_vue_5.x",
}


class CheckResult:
    def __init__(self) -> None:
        self.items: list[tuple[str, bool, str]] = []

    def add(self, name: str, ok: bool, detail: str = "") -> None:
        self.items.append((name, ok, detail))
        mark = "PASS" if ok else "FAIL"
        print(f"  [{mark}] {name}" + (f" — {detail}" if detail else ""))

    @property
    def ok(self) -> bool:
        return all(x[1] for x in self.items)


def gen_aes_key() -> bytes:
    chars = string.ascii_letters + string.digits
    return "".join(secrets.choice(chars) for _ in range(32)).encode("utf-8")


def encrypt_aes_ecb(plaintext: bytes, key: bytes) -> str:
    padder = PKCS7(128).padder()
    padded = padder.update(plaintext) + padder.finalize()
    cipher = Cipher(algorithms.AES(key), modes.ECB())
    enc = cipher.encryptor()
    ct = enc.update(padded) + enc.finalize()
    return base64.b64encode(ct).decode("ascii")


def encrypt_rsa(aes_key_b64: str) -> str:
    pub = serialization.load_pem_public_key(PUB_PEM.encode())
    encrypted = pub.encrypt(aes_key_b64.encode("utf-8"), padding.PKCS1v15())
    return base64.b64encode(encrypted).decode("ascii")


def http_json(
    base: str,
    method: str,
    path: str,
    token: str | None = None,
    body: Any | None = None,
    encrypt: bool = False,
) -> dict[str, Any]:
    headers = {
        "Content-Type": "application/json;charset=UTF-8",
        "clientid": CLIENT_ID,
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = None
    if body is not None:
        raw = json.dumps(body, ensure_ascii=False).encode("utf-8")
        if encrypt:
            aes_key = gen_aes_key()
            aes_key_b64 = base64.b64encode(aes_key).decode("ascii")
            headers["encrypt-key"] = encrypt_rsa(aes_key_b64)
            data = encrypt_aes_ecb(raw, aes_key).encode("utf-8")
        else:
            data = raw
    req = urllib.request.Request(base + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=45) as resp:
            text = resp.read().decode("utf-8")
            return json.loads(text) if text else {"code": resp.status}
    except urllib.error.HTTPError as e:
        text = e.read().decode("utf-8", errors="replace")
        try:
            return json.loads(text)
        except Exception:
            return {"code": e.code, "msg": text}
    except Exception as e:
        return {"code": -1, "msg": str(e)}


def login(base: str, username: str, password: str = "123456") -> str:
    r = http_json(
        base,
        "POST",
        "/auth/login",
        body={
            "tenantId": "000000",
            "username": username,
            "password": password,
            "clientId": CLIENT_ID,
            "grantType": "password",
        },
        encrypt=True,
    )
    if r.get("code") != 200:
        raise RuntimeError(f"login failed {username}: {r}")
    data = r["data"]
    return data.get("access_token") or data.get("accessToken")


def db_connect(cfg: dict[str, Any]):
    return pymysql.connect(
        host=cfg["host"],
        port=int(cfg["port"]),
        user=cfg["user"],
        password=cfg["password"],
        database=cfg["database"],
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
    )


def db_membership(conn, user_id: int) -> list[dict[str, Any]]:
    with conn.cursor() as cur:
        cur.execute(
            "SELECT user_id, dept_id, is_primary, is_leader, order_num "
            "FROM sys_user_dept WHERE user_id=%s ORDER BY order_num, dept_id",
            (user_id,),
        )
        return list(cur.fetchall())


def flatten_dept_ids(nodes: list[dict[str, Any]] | None) -> list[int]:
    out: list[int] = []
    for n in nodes or []:
        if n.get("id") is not None:
            out.append(int(n["id"]))
        out.extend(flatten_dept_ids(n.get("children")))
    return out


def pick_secondary(dept_ids: list[int], primary: int) -> int | None:
    for d in dept_ids:
        if d != primary:
            return d
    return None


def assert_backend_has_multi_org(base: str, admin_token: str) -> None:
    d = http_json(base, "GET", "/system/user/1", token=admin_token)
    user = ((d.get("data") or {}).get("user") or {})
    if "secondaryDeptIds" not in user and "deptIds" not in user:
        raise RuntimeError(
            "Running backend does NOT expose secondaryDeptIds/deptIds. "
            "Restart IDEA/Spring Boot with the latest compile (target/classes already has the fields)."
        )


def run(args: argparse.Namespace) -> int:
    checks = CheckResult()
    base = args.base.rstrip("/")
    print(f"== accept multi-org @ {base} ==")

    try:
        admin = login(base, "admin", args.admin_password)
    except Exception as e:
        print(f"FATAL: admin login failed: {e}")
        return 2

    try:
        assert_backend_has_multi_org(base, admin)
        checks.add("backend_exposes_multi_org_fields", True)
    except Exception as e:
        checks.add("backend_exposes_multi_org_fields", False, str(e))
        print("\nAbort: restart backend first, then re-run this script.")
        return 1

    detail = http_json(base, "GET", f"/system/user/list?pageNum=1&pageSize=50&userName={args.user}", token=admin)
    rows = detail.get("rows") or []
    if not rows:
        # fallback: list all and find
        detail = http_json(base, "GET", "/system/user/list?pageNum=1&pageSize=50", token=admin)
        rows = [r for r in (detail.get("rows") or []) if r.get("userName") == args.user]
    if not rows:
        checks.add("find_test_user", False, f"user {args.user} not found")
        return 1
    target = rows[0]
    user_id = int(target["userId"])
    primary = int(target["deptId"]) if target.get("deptId") is not None else None
    checks.add("find_test_user", primary is not None, f"userId={user_id} primary={primary}")
    if primary is None:
        return 1

    info = http_json(base, "GET", f"/system/user/{user_id}", token=admin)
    data = info.get("data") or {}
    user = data.get("user") or {}
    role_ids = data.get("roleIds") or user.get("roleIds") or []
    post_ids = data.get("postIds") or user.get("postIds") or []
    orig_secondary = list(user.get("secondaryDeptIds") or [])

    tree = http_json(base, "GET", "/system/user/deptTree", token=admin)
    dept_ids = flatten_dept_ids(tree.get("data") or [])
    secondary = pick_secondary(dept_ids, primary)
    checks.add("pick_secondary_dept", secondary is not None, f"candidates={dept_ids[:8]}... pick={secondary}")
    if secondary is None:
        return 1

    payload = {
        "userId": user_id,
        "userName": user.get("userName") or args.user,
        "nickName": user.get("nickName") or args.user,
        "deptId": primary,
        "phonenumber": user.get("phonenumber"),
        "email": user.get("email"),
        "sex": user.get("sex") or "0",
        "status": user.get("status") or "0",
        "remark": user.get("remark"),
        "roleIds": role_ids,
        "postIds": post_ids,
        "secondaryDeptIds": [secondary],
    }
    put = http_json(base, "PUT", "/system/user", token=admin, body=payload)
    checks.add("save_primary_plus_secondary", put.get("code") == 200, str(put.get("msg")))

    after = http_json(base, "GET", f"/system/user/{user_id}", token=admin)
    au = (after.get("data") or {}).get("user") or {}
    sec = [int(x) for x in (au.get("secondaryDeptIds") or [])]
    all_ids = [int(x) for x in (au.get("deptIds") or [])]
    checks.add(
        "detail_secondaryDeptIds",
        secondary in sec and primary not in sec,
        f"secondaryDeptIds={sec}",
    )
    checks.add(
        "detail_deptIds_union",
        primary in all_ids and secondary in all_ids,
        f"deptIds={all_ids}",
    )

    with db_connect(DEFAULT_DB) as conn:
        rows_db = db_membership(conn, user_id)
        prim_rows = [r for r in rows_db if r["is_primary"] == "Y"]
        sec_rows = [r for r in rows_db if r["is_primary"] == "N"]
        checks.add(
            "db_two_rows_primary_secondary",
            len(prim_rows) == 1
            and int(prim_rows[0]["dept_id"]) == primary
            and any(int(r["dept_id"]) == secondary for r in sec_rows),
            f"rows={rows_db}",
        )

    listed = http_json(base, "GET", f"/system/user/list/dept/{secondary}", token=admin)
    listed_users = listed.get("data") or []
    found = any(int(u.get("userId")) == user_id for u in listed_users if u.get("userId") is not None)
    checks.add("list_by_secondary_dept_includes_user", found, f"count={len(listed_users)}")

    # re-login as target user
    try:
        utoken = login(base, args.user, args.user_password)
        uinfo = http_json(base, "GET", "/system/user/getInfo", token=utoken)
        uu = (uinfo.get("data") or {}).get("user") or {}
        login_dept_ids = [int(x) for x in (uu.get("deptIds") or [])]
        checks.add(
            "relogin_getInfo_deptIds_union",
            primary in login_dept_ids and secondary in login_dept_ids,
            f"deptIds={login_dept_ids}",
        )
    except Exception as e:
        checks.add("relogin_getInfo_deptIds_union", False, str(e))

    # multi leader on secondary dept (best-effort; restore after)
    dept_detail = http_json(base, "GET", f"/system/dept/{secondary}", token=admin)
    dept = (dept_detail.get("data") or {}) if isinstance(dept_detail.get("data"), dict) else {}
    if dept.get("deptId") is not None:
        orig_leader_ids = list(dept.get("leaderIds") or ([dept["leader"]] if dept.get("leader") else []))
        new_leaders = list(dict.fromkeys([*(int(x) for x in orig_leader_ids if x is not None), user_id]))
        dept_payload = {
            "deptId": dept.get("deptId"),
            "parentId": dept.get("parentId"),
            "deptName": dept.get("deptName"),
            "orderNum": dept.get("orderNum"),
            "status": dept.get("status") or "0",
            "leaderIds": new_leaders,
            "phone": dept.get("phone"),
            "email": dept.get("email"),
        }
        dput = http_json(base, "PUT", "/system/dept", token=admin, body=dept_payload)
        ok_put = dput.get("code") == 200
        checks.add("dept_multi_leader_save", ok_put, str(dput.get("msg")))
        if ok_put:
            with db_connect(DEFAULT_DB) as conn:
                with conn.cursor() as cur:
                    cur.execute(
                        "SELECT is_leader FROM sys_user_dept WHERE user_id=%s AND dept_id=%s",
                        (user_id, secondary),
                    )
                    row = cur.fetchone()
                checks.add(
                    "db_is_leader_on_secondary",
                    row is not None and row.get("is_leader") == "Y",
                    str(row),
                )
            # restore leaders
            dept_payload["leaderIds"] = [int(x) for x in orig_leader_ids if x is not None]
            http_json(base, "PUT", "/system/dept", token=admin, body=dept_payload)
    else:
        checks.add("dept_multi_leader_save", False, f"cannot load dept {secondary}: {dept_detail}")

    # cleanup secondary unless kept
    if not args.keep_secondary:
        payload["secondaryDeptIds"] = [int(x) for x in orig_secondary]
        restore = http_json(base, "PUT", "/system/user", token=admin, body=payload)
        checks.add("restore_original_secondary", restore.get("code") == 200, str(restore.get("msg")))
    else:
        checks.add("restore_original_secondary", True, f"kept secondary={secondary} for UI follow-up")

    print()
    print("== summary ==")
    failed = [n for n, ok, _ in checks.items if not ok]
    if failed:
        print(f"FAILED ({len(failed)}): {', '.join(failed)}")
        return 1
    print("ALL CHECKS PASSED")
    print("Manual remainders: browser UI form, DataScope project visibility, delete-user cleanup.")
    return 0


def main() -> None:
    p = argparse.ArgumentParser(description="Accept user multi-org membership via API+DB")
    p.add_argument("--base", default="http://127.0.0.1:8080")
    p.add_argument("--user", default="rpm_specialist")
    p.add_argument("--user-password", default="123456")
    p.add_argument("--admin-password", default="123456")
    p.add_argument(
        "--keep-secondary",
        action="store_true",
        help="Do not restore original secondary after tests (leave fixture for UI)",
    )
    args = p.parse_args()
    raise SystemExit(run(args))


if __name__ == "__main__":
    main()
