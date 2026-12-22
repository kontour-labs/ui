#!/usr/bin/env bash
# Runs the browser tests in Playwright's own Linux container: its three browsers
# at the right version, and the fonts and rasteriser the pictures were drawn with.
# Text is drawn differently on every system, so a picture taken straight on a Mac
# matches nothing.
#
#   scripts/browsers.sh                                  everything, as CI runs it
#   scripts/browsers.sh --project=firefox                any of Playwright's arguments
#   scripts/browsers.sh --project=screenshots --update-snapshots
#
# The container installs its own node_modules, into volumes: the ones out here
# are for this machine.
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(node -p "require('./package-lock.json').packages['node_modules/@playwright/test'].version")
exec docker run --rm --init --ipc=host -e CI=true -e HOME=/root \
	-v "$PWD:/work" \
	-v kontour-svelte-modules:/work/node_modules \
	-v kontour-svelte-ui-modules:/work/packages/ui/node_modules \
	-v kontour-svelte-catalog-modules:/work/packages/ui-catalog/node_modules \
	-w /work "mcr.microsoft.com/playwright:v$version-noble" \
	bash -c 'npm install --no-audit --no-fund --no-save >/dev/null && cd packages/ui-catalog && exec npx playwright test "$@"' _ "$@"
