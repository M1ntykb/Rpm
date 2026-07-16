#!/usr/bin/env bash
# RPM production Tesseract / tessdata readiness check (Linux)
# Usage: bash script/shell/rpm_prod_tesseract_check.sh [/opt/rpm/tessdata]

set -euo pipefail

TESSDATA="${1:-${TESSDATA_PREFIX:-/opt/rpm/tessdata}}"
PASS=0
FAIL=0
WARN=0

pass() { echo "  PASS: $*"; PASS=$((PASS + 1)); }
fail() { echo "  FAIL: $*" >&2; FAIL=$((FAIL + 1)); }
warn() { echo "  WARN: $*"; WARN=$((WARN + 1)); }
info() { echo "  INFO: $*"; }

echo "[prod-ocr] === RPM production OCR check ==="
info "tessdata dir: $TESSDATA"

if command -v tesseract >/dev/null 2>&1; then
  pass "tesseract in PATH: $(command -v tesseract)"
  info "$(tesseract --version 2>&1 | head -1)"
else
  fail "tesseract not found (install tesseract-ocr + tesseract-ocr-chi-sim)"
fi

if [[ -d "$TESSDATA" ]]; then
  pass "tessdata directory exists: $TESSDATA"
else
  fail "tessdata directory missing: $TESSDATA"
fi

for lang in chi_sim eng; do
  f="$TESSDATA/${lang}.traineddata"
  if [[ -f "$f" ]]; then
    mb=$(du -m "$f" | cut -f1)
    pass "${lang}.traineddata (${mb}M)"
  else
    fail "${lang}.traineddata missing in $TESSDATA"
  fi
done

if [[ -f "$TESSDATA/osd.traineddata" ]]; then
  pass "osd.traineddata (optional)"
else
  warn "osd.traineddata missing (optional)"
fi

if command -v tesseract >/dev/null 2>&1; then
  export TESSDATA_PREFIX="$TESSDATA"
  if tesseract --list-langs 2>&1 | grep -q '^chi_sim$'; then
    pass "tesseract --list-langs includes chi_sim"
  else
    fail "chi_sim not in tesseract language list"
  fi
fi

# Optional: probe local backend OCR config endpoint
BASE_URL="${RPM_BASE_URL:-http://127.0.0.1:8080}"
if curl -sf --max-time 5 "$BASE_URL/actuator/health" >/dev/null 2>&1 || \
   curl -sf --max-time 5 "$BASE_URL/auth/tenant/list" >/dev/null 2>&1; then
  info "backend reachable at $BASE_URL (manual OCR parse test recommended after enable)"
else
  warn "backend not reachable at $BASE_URL (skip HTTP probe)"
fi

echo "[prod-ocr] === Summary ==="
echo "  Passed:   $PASS"
echo "  Failed:   $FAIL"
echo "  Warnings: $WARN"

if [[ $FAIL -gt 0 ]]; then
  echo "[prod-ocr] Fix failures before setting ocr-enabled: true in application-prod.yml"
  exit 1
fi

echo "[prod-ocr] Ready for production OCR enable. See docs/rpm_prod_tesseract_deploy.md"
exit 0
