#!/usr/bin/env bash
set -o errexit -o nounset -o pipefail

repo="$(cd "$(dirname "${BASH_SOURCE[0]}")" && cd .. && pwd)"
source "${repo}/scripts/lib/common-functions.sh"

function main {
  run_prettier_write
}

function run_prettier_write {
  for dir in "$repo/infra" "$repo/playwright" "$repo/viestinvalitys-ui" "$repo/playwright-viestinvalitys-ui"; do
    cd "$dir"
    init_nodejs
    pnpm_ci_if_needed
    local -a ignore_args=("--ignore-path=$repo/.gitignore" "--ignore-path=$repo/.prettierignore")
    if [ -f ".gitignore" ]; then
      ignore_args+=("--ignore-path=.gitignore")
    fi
    pnpm exec prettier . --write "${ignore_args[@]}"
  done
}

main "$@"
