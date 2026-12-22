#!/usr/bin/env bash
set -o errexit -o nounset -o pipefail

repo="$(cd "$(dirname "${BASH_SOURCE[0]}")" && cd ../.. && pwd)"
source "${repo}/scripts/lib/common-functions.sh"

function main {
  run_prettier_check
}

function run_prettier_check {
  local -a failed_dirs=()
  for dir in "$repo/infra" "$repo/playwright" "$repo/viestinvalitys-ui" "$repo/playwright-viestinvalitys-ui"; do
    cd "$dir"
    init_nodejs
    pnpm_ci_if_needed
    local -a ignore_args=("--ignore-path=$repo/.gitignore" "--ignore-path=$repo/.prettierignore")
    if [ -f ".gitignore" ]; then
      ignore_args+=("--ignore-path=.gitignore")
    fi
    if ! pnpm exec prettier . --check "${ignore_args[@]}"; then
      failed_dirs+=("$dir")
    fi
  done
  if [ "${#failed_dirs[@]}" -gt 0 ]; then
    for dir in "${failed_dirs[@]}"; do
      log ERROR "Prettier check failed in: $dir"
    done
    log ERROR "Run scripts/format-code.sh to fix formatting"
    exit 1
  fi
}

main "$@"
