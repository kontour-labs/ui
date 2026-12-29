package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.InfoCircle
import io.kontour.icons.tabler.outline.Palette
import io.kontour.ui.catalog.apps.AppsPage
import io.kontour.ui.components.display.Card
import io.kontour.ui.components.display.CardVariant
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.DemoContentForTest
import io.kontour.ui.demo.demoFamilies
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme

/**
 * What the sweeps draw: the gallery's own pages, and a sheet of each group's
 * examples.
 *
 * The gallery gives every component a page to itself, and a hundred and forty
 * pictures of those would be reviewed by nobody. A group's examples down one
 * page are what a reader of a changed golden can take in, and what fits a
 * window when they are drawn there fits it on their own page too.
 */
internal class Page(
    val title: String,
    val icon: ImageVector,
    val content: @Composable (Modifier) -> Unit,
)

internal val pages: List<Page> = listOf(
    Page("About", Tabler.Outline.InfoCircle) { modifier ->
        Box(modifier.pageScroll()) { AboutShowcase(Modifier.fillMaxWidth()) }
    },
    Page("Apps", Tabler.Outline.InfoCircle) { AppsPage(it) },
    Page("Theme", Tabler.Outline.Palette) { modifier -> Box(modifier) { ThemePage(CatalogSettings()) } },
) + Tool.entries.map { tool ->
    Page(tool.title, tool.icon) { modifier -> Box(modifier) { ToolPage(tool, CatalogSettings()) } }
} + demoFamilies.map { family ->
    Page(family.name, family.icon) { modifier ->
        LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        ) {
            items(family.demos, key = { it.slug }) { demo ->
                Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
                    Text(demo.name, style = Theme.typography.titleSmall)
                    DemoCard(demo)
                }
            }
        }
    }
}

/** An example on a card of its own, as its page has it and without its controls. */
@Composable
internal fun DemoCard(demo: ComponentDemo, modifier: Modifier = Modifier) {
    Card(variant = CardVariant.Outlined, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DemoContentForTest(demo, emptyMap())
        }
    }
}
