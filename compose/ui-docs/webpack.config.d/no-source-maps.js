// No source map in a production bundle.
//
// The Kotlin plugin generates its webpack config with `devtool = 'source-map'`
// unconditionally, so `ui-docs.js.map` was built and — because the deploy step
// copies the distribution wholesale — shipped. Nobody fetches it without
// devtools open, but it is pure weight in the Pages artifact and it takes real
// time to emit on every CI run.
//
// Since Kotlin 2.4.20 the plugin sets `devtool` to false itself and adds a
// `SourceMapDevToolPlugin` instead, which `devtool` does not turn off: the map
// was back, 1.9MB of it, in the first build on Compose 1.13 (2026-12-04, 0.5.7),
// and `check-bundle-size.py` found it. So the plugin is taken out too, and the
// loader that reads the maps of what is bundled, which only a map needs.
//
// Development keeps its map: that is the build you are debugging.
if (config.mode === 'production') {
    config.devtool = false;
    config.plugins = config.plugins.filter(plugin => plugin.constructor.name !== 'SourceMapDevToolPlugin');
    config.module.rules = config.module.rules.filter(rule =>
        !(Array.isArray(rule.use) && rule.use.includes('source-map-loader')));
}
