#!/usr/bin/env bash
# Runs the browser tests in Playwright's own Linux container: its three browsers
# at the right version, and the fonts and rasteriser the pictures were drawn with.
# Text is drawn differently on every system, so a picture taken straight on a Mac
# matches nothing.
#
#   scripts/browsers.sh                                  everything, as CI runs it
#   scripts/browsers.sh --project=firefox                any of Playwright's arguments
#   scripts/browsers.sh --project=screenshots --update-snapshots
#   scripts/browsers.sh --docs …                         the documentation site's, the same way
#
# The container installs its own node_modules, into volumes: the ones out here
# are for this machine.
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(node -p "require('./package-lock.json').packages['node_modules/@playwright/test'].version")
# A set for each checkout, so that two can run at once.
set_=kontour-svelte-$(pwd | cksum | cut -d' ' -f1)
package=ui-catalog
if [ "${1:-}" = --docs ]; then package=ui-docs; shift; fi
# The site is made from the pages and the tokens, which are above this folder. With
# Compose's own list of its API it has the explanations of its parameters too.
exec docker run --rm --init --ipc=host --memory=4g -e CI=true -e HOME=/root \
	-v "$PWD:/repo/svelte" -v "$PWD/../docs:/repo/docs:ro" -v "$PWD/../design:/repo/design:ro" \
	$([ -d ../compose/ui/build/api-reference ] && echo "-v $PWD/../compose/ui/build/api-reference:/repo/compose/ui/build/api-reference:ro") \
	-v $set_-root:/repo/svelte/node_modules \
	-v $set_-ui:/repo/svelte/packages/ui/node_modules \
	-v $set_-haptics:/repo/svelte/packages/haptics/node_modules \
	-v $set_-charts:/repo/svelte/packages/ui-charts/node_modules \
	-v $set_-kit:/repo/svelte/packages/ui-kit/node_modules \
	-v $set_-catalog:/repo/svelte/packages/ui-catalog/node_modules \
	-v $set_-samples:/repo/svelte/packages/ui-samples/node_modules \
	-v $set_-docs:/repo/svelte/packages/ui-docs/node_modules \
	-w /repo/svelte "mcr.microsoft.com/playwright:v$version-noble" \
	bash -c 'npm install --no-audit --no-fund --no-save >/dev/null && cd packages/'$package' && exec npx playwright test "$@"' _ "$@"
