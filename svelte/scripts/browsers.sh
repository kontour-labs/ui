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
# A set for each checkout, so that two can run at once.
set_=kontour-svelte-$(pwd | cksum | cut -d' ' -f1)
# The tokens and the test cases are above this folder.
exec docker run --rm --init --ipc=host --memory=4g -e CI=true -e HOME=/root \
	-v "$PWD:/repo/svelte" -v "$PWD/../design:/repo/design:ro" \
	-v $set_-root:/repo/svelte/node_modules \
	-v $set_-ui:/repo/svelte/packages/ui/node_modules \
	-v $set_-haptics:/repo/svelte/packages/haptics/node_modules \
	-v $set_-charts:/repo/svelte/packages/ui-charts/node_modules \
	-v $set_-kit:/repo/svelte/packages/ui-kit/node_modules \
	-v $set_-catalog:/repo/svelte/packages/ui-catalog/node_modules \
	-w /repo/svelte "mcr.microsoft.com/playwright:v$version-noble" \
	bash -c 'npm install --no-audit --no-fund --no-save >/dev/null && cd packages/ui-catalog && exec npx playwright test "$@"' _ "$@"
