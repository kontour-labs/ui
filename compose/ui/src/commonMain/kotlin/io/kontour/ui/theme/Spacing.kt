package io.kontour.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The spacing scale — a 4dp grid, named to match the `--space-*` custom
 * properties of the web styles, so values port across without arithmetic.
 *
 * | Token | | Typical use |
 * |---|---|---|
 * | [xxs] | 4dp | Gap between an icon and its label |
 * | [xs] | 8dp | Between buttons or chips side by side |
 * | [sm] | 12dp | Between the things inside a card |
 * | [md] | 16dp | Screen gutter; inside a card or a sheet; between form fields |
 * | [lg] | 24dp | Between the sections of a page; inside a dialog |
 * | [xl] | 32dp | Under the last thing on a page |
 * | [xxl] | 40dp | Around a screen's hero |
 *
 * Rows in a group are not on the scale: they are
 * [io.kontour.ui.components.list.ListItemDefaults.Spacing] apart, which the
 * group puts there. The table of what goes between what is in the docs'
 * `patterns.md`, under "Space: what a component gives, and what you add".
 * Until 2026-12-02 [sm] said "between related rows", which is the gap that
 * turns a group of rows into a stack of separate cards.
 *
 * Reach for [of] only when a one-off genuinely does not fit the scale — it
 * still snaps to the 4dp grid, so `of(3)` is 12dp. If you find yourself calling
 * it repeatedly for the same value, that value wants a name here instead.
 *
 * @property xxs Between an icon and its label.
 * @property xs Between buttons or chips side by side.
 * @property sm Between the things inside a card.
 * @property md At the sides of the screen, inside a card or a sheet, and
 *   between form fields.
 * @property lg Between the sections of a page, and inside a dialog.
 * @property xl Under the last thing on a page.
 * @property xxl Around a screen's hero.
 */
@Immutable
data class Spacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 40.dp,
) {
    /**
     * [steps] × 4dp, for the rare measurement the named scale does not cover.
     *
     * @param steps How many 4dp steps.
     */
    fun of(steps: Int): Dp = (steps * 4).dp
}
