# -*- coding: utf-8 -*-
"""warm-flow TenantHandler 验证：新流程实例 tenant_id=000000 且待办列表可见。结束自动清理。"""
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.stdout.reconfigure(encoding="utf-8")

import rpm_upgrade_special_e2e as e  # noqa: E402


def main():
    auth = e.login()
    _, draft = e.http("POST", e.BASE + "/rpm/project", headers=auth, data={
        "projectName": "租户填充验证草稿-勿用", "projectKind": "OPEN_TOPIC", "projectCategory": "O",
        "planId": e.PLAN_OPEN, "leaderUserId": 1, "undertakingDeptId": 103,
        "openExt": {"openYear": 2026, "guideName": "租户验证指南"}})
    pid = draft.get("data")
    e.must(draft.get("code") == 200 and pid, "draft create %s" % draft.get("code"))
    try:
        _, pre = e.http("PUT", e.BASE + "/rpm/project/submit/pre/%s" % pid, headers=auth)
        e.must(pre.get("code") == 200, "submitPre %s %s" % (pre.get("code"), pre.get("msg")))
        fid = None
        for _ in range(20):
            time.sleep(1.5)
            _, d = e.http("GET", e.BASE + "/rpm/project/%s" % pid, headers=auth)
            fid = (d.get("data") or {}).get("flowInstanceId")
            if fid:
                break
        e.must(bool(fid), "flowInstanceId 回写")
        t = e.mysql_exec("ry_vue_5.x", "SELECT tenant_id, node_code, flow_status FROM flow_instance WHERE id=%s" % fid)
        print("flow_instance:", t)
        e.must(t.split("\t")[0].strip() == "000000", "flow_instance tenant_id=000000, got %s" % t)
        t2 = e.mysql_exec("ry_vue_5.x", "SELECT tenant_id, node_code FROM flow_task WHERE instance_id=%s ORDER BY id DESC LIMIT 1" % fid)
        print("flow_task:", t2)
        e.must(t2.split("\t")[0].strip() == "000000", "flow_task tenant_id=000000, got %s" % t2)
        # 修复前症状：Outbox 起的流程在待办列表查不到
        _, wait = e.http("GET", e.BASE + "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=50&flowCode=rpm_project_pre_apply", headers=auth)
        rows = wait.get("rows") or []
        hit = [r for r in rows if str(r.get("businessId") or "").startswith(str(pid))]
        e.must(len(hit) > 0, "待办列表可见（修复前查不到） rows=%d" % len(rows))
        print("TENANT FIX PASS; task node=%s status=%s" % (hit[0].get("nodeCode"), hit[0].get("flowStatus")))
    finally:
        _, ob = e.http("GET", e.BASE + "/rpm/workflow/outbox/dead?pageNum=1&pageSize=5", headers=auth)
        print("dead list:", len(ob.get("rows") or []))
        e.http("DELETE", e.BASE + "/rpm/project/%s" % pid, headers=auth)
        print("draft cleaned:", pid)


if __name__ == "__main__":
    main()
