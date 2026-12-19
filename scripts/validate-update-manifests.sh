#!/usr/bin/env bash
# 校验升级清单（update manifest）是否符合规范，防止发布后客户端误报/拒绝安装。
#
# 检查项：
#   1. name 必须是 vX.Y.Z-yyyyMMddHHmm（带 12 位构建时间戳，beta 为 vX.Y.Z-beta-yyyyMMddHHmm）
#   2. code 与 versionName 与 app/build.gradle 一致
#   3. sha256 是合法 64 位十六进制（若同目录有同名 .apk，进一步校验逐字节一致）
#   4. size 与 APK 实际字节数一致（若有 APK）
#
# 用法：
#   bash scripts/validate-update-manifests.sh <清单目录或若干 json>
# 退出码：0 全部通过；1 存在问题。
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GRADLE="$ROOT/app/build.gradle"

EXPECTED_CODE="$(sed -n 's/^[[:space:]]*versionCode[[:space:]]*\([0-9][0-9]*\).*/\1/p' "$GRADLE" | head -1)"
EXPECTED_VER="$(sed -n 's/^[[:space:]]*versionName[[:space:]]*"\([^"]*\)".*/\1/p' "$GRADLE" | head -1)"

if [ -z "$EXPECTED_CODE" ] || [ -z "$EXPECTED_VER" ]; then
  echo "无法从 $GRADLE 读取 versionCode/versionName" >&2
  exit 1
fi

TARGETS=()
for arg in "$@"; do
  if [ -d "$arg" ]; then
    while IFS= read -r f; do TARGETS+=("$f"); done < <(find "$arg" -maxdepth 1 -name '*.json' | sort)
  else
    TARGETS+=("$arg")
  fi
done

if [ "${#TARGETS[@]}" -eq 0 ]; then
  echo "用法: bash scripts/validate-update-manifests.sh <清单目录或若干 json>" >&2
  exit 1
fi

FAIL=0
check() {
  local file="$1"
  echo "==> $file"
  python3 - "$file" "$EXPECTED_CODE" "$EXPECTED_VER" <<'PY'
import json, os, re, sys, hashlib

path, expected_code, expected_ver = sys.argv[1], int(sys.argv[2]), sys.argv[3]
errors = []
notes = []
try:
    with open(path, encoding='utf-8') as fh:
        d = json.load(fh)
except Exception as e:
    print(f"  [FAIL] 无法解析 JSON: {e}")
    sys.exit(1)

name = d.get('name', '')
ver = d.get('versionName', '')
code = d.get('code')
sha = d.get('sha256', '')
size = d.get('size')

# 1. name 必须带构建时间戳（稳定版 vX.Y.Z-yyyyMMddHHmm，beta 版 vX.Y.Z-beta-yyyyMMddHHmm）
m = re.fullmatch(r'v(\d+\.\d+\.\d+)(?:-beta)?-(\d{12,14})', str(name))
if not m:
    errors.append(f"name='{name}' 不带 yyyyMMddHHmm 时间戳（会触发 isNewer 兜底，导致已装最新版仍提示可更新）")
else:
    if m.group(1) != expected_ver:
        errors.append(f"name 版本号 {m.group(1)} 与 versionName {ver} / build.gradle {expected_ver} 不一致")

# 2. code / versionName 与 build.gradle 一致
if code != expected_code:
    errors.append(f"code={code} 与 build.gradle versionCode={expected_code} 不一致")
if ver != expected_ver:
    errors.append(f"versionName={ver} 与 build.gradle versionName={expected_ver} 不一致")

# 3. sha256 格式
if not re.fullmatch(r'[0-9a-fA-F]{64}', str(sha)):
    errors.append(f"sha256='{sha}' 不是合法 64 位十六进制")

# 4. 若有同名 APK，校验逐字节一致
base = os.path.splitext(path)[0]
apk = base + '.apk'
if os.path.isfile(apk):
    h = hashlib.sha256()
    total = 0
    with open(apk, 'rb') as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b''):
            h.update(chunk); total += len(chunk)
    if h.hexdigest().lower() != str(sha).lower():
        errors.append(f"sha256 与 {os.path.basename(apk)} 实际不符（清单 {sha}，实际 {h.hexdigest()}）")
    if size is not None and size != total:
        errors.append(f"size={size} 与 {os.path.basename(apk)} 实际 {total} 不符")
    notes.append(f"已核对 {os.path.basename(apk)}")
else:
    notes.append("未找到同名 APK，跳过 sha256/size 逐字节校验")

for n in notes:
    print(f"  [note] {n}")
if errors:
    for e in errors:
        print(f"  [FAIL] {e}")
    sys.exit(1)
print("  [OK] 通过")
PY
  rc=$?
  [ "$rc" -ne 0 ] && FAIL=1
}

for f in "${TARGETS[@]}"; do
  check "$f"
done

if [ "$FAIL" -ne 0 ]; then
  echo ""
  echo "校验失败：请修正后重新发布。参见 docs/qingying-update-manifest-spec.md" >&2
  exit 1
fi

echo ""
echo "全部清单校验通过。"
