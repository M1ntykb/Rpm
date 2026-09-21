# -*- coding: utf-8 -*-
"""本机 MinIO -> 远端 MinIO 缺对象迁移（幂等：远端已有则跳过）。"""
import sys

import boto3
from botocore.client import Config

sys.stdout.reconfigure(encoding="utf-8")

LOCAL = dict(endpoint_url="http://127.0.0.1:9000", aws_access_key_id="M1nt031019", aws_secret_access_key="M1nt031019")
REMOTE = dict(endpoint_url="http://172.16.17.102:9994", aws_access_key_id="minio", aws_secret_access_key="Hky_2103_minio")
# 仅同步业务桶；本机 archive 桶是 MinIO 安装包/签名校验缓存（minio.exe、minio.RELEASE.*），非业务附件
BUCKETS = ["cxzx-project-manage"]


def client(cfg):
    return boto3.client("s3", config=Config(signature_version="s3v4"), region_name="us-east-1", **cfg)


def keys(s3, bucket):
    out = {}
    token = None
    while True:
        kw = {"Bucket": bucket}
        if token:
            kw["ContinuationToken"] = token
        try:
            resp = s3.list_objects_v2(**kw)
        except Exception as e:
            print(f"list {bucket} failed: {e}")
            return out
        for obj in resp.get("Contents", []):
            out[obj["Key"]] = obj["Size"]
        if not resp.get("IsTruncated"):
            break
        token = resp.get("NextContinuationToken")
    return out


def main():
    lc, rc = client(LOCAL), client(REMOTE)
    total_copied = total_skip = total_fail = 0
    for bucket in BUCKETS:
        lk = keys(lc, bucket)
        rk = keys(rc, bucket)
        missing = {k: v for k, v in lk.items() if k not in rk}
        print(f"[{bucket}] local={len(lk)} remote={len(rk)} missing_remote={len(missing)}")
        for k, size in missing.items():
            try:
                body = lc.get_object(Bucket=bucket, Key=k)["Body"].read()
                rc.put_object(Bucket=bucket, Key=k, Body=body)
                total_copied += 1
                print("  copied", k, size)
            except Exception as e:
                total_fail += 1
                print("  FAIL", k, str(e)[:120])
        total_skip += len(set(lk) & set(rk))
    print(f"DONE copied={total_copied} skipped_existing={total_skip} failed={total_fail}")
    if total_fail:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
