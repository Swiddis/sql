#!/usr/bin/env bash
# Advisory Semgrep scan for O(n) name lookups inside loops (RelBuilder.field(String), List.contains).
# Usage: scripts/lint/semgrep-rb.sh [--strict] [--test] [path...]
#   default  scan */src/main, print findings, exit 0
#   --strict exit 1 when there are findings
#   --test   run the annotated fixtures in config/semgrep and exit
# Not wired into Gradle or CI. Needs `semgrep` (pipx install semgrep).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
CFG="$ROOT/config/semgrep"
STRICT=0
TARGETS=()
for a in "$@"; do
  case "$a" in
    --strict) STRICT=1 ;;
    --test) exec semgrep --test "$CFG" ;;
    -h|--help) sed -n '2,7p' "${BASH_SOURCE[0]}"; exit 0 ;;
    *) TARGETS+=("$a") ;;
  esac
done
command -v semgrep >/dev/null || { echo "semgrep not found (pipx install semgrep)" >&2; exit 2; }
if [ ${#TARGETS[@]} -eq 0 ]; then
  # Pass each */src/main root explicitly. `--exclude test` on a bare directory dropped
  # CalciteRelNodeVisitor.java in an earlier spike.
  while IFS= read -r d; do TARGETS+=("$d"); done < <(cd "$ROOT" && ls -d ./*/src/main 2>/dev/null)
fi
cd "$ROOT"
OUT="$(mktemp)"; trap 'rm -f "$OUT"' EXIT
semgrep scan --config "$CFG" --metrics=off --disable-version-check --quiet \
  --json -o "$OUT" "${TARGETS[@]}" >/dev/null 2>&1 || true
rc=0
python3 - "$OUT" <<'PY' || rc=$?
import json,sys,collections
r=json.load(open(sys.argv[1]))
res=r.get("results",[])
for x in sorted(res,key=lambda x:(x["path"],x["start"]["line"])):
    print(f'{x["path"]}:{x["start"]["line"]}: {x["check_id"].split(".")[-1]}')
c=collections.Counter(x["check_id"].split(".")[-1] for x in res)
print("findings:",len(res),dict(c),file=sys.stderr)
for e in r.get("errors",[]): print("error:",e.get("message","")[:200],file=sys.stderr)
sys.exit(1 if res else 0)
PY
if [ "$STRICT" = 1 ]; then exit "$rc"; fi
exit 0
