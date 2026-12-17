package io.kontour.ui.samples

import androidx.compose.foundation.layout.PaddingValues
import io.kontour.ui.sheet.SheetPartPin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import io.kontour.ui.components.text.SearchField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.CurrentLocation
import io.kontour.icons.tabler.outline.Star
import io.kontour.icons.tabler.outline.Stack2
import io.kontour.icons.tabler.outline.User
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonVariant
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.Text
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.BottomSheetDefaults
import io.kontour.ui.sheet.DragHandle
import io.kontour.ui.sheet.FloatingControlPlacement
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.ModalSideSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.sheet.SheetSide
import io.kontour.ui.sheet.SideSheet
import io.kontour.ui.sheet.rememberSheetState
import io.kontour.ui.sheet.sheetPeekAnchor
import io.kontour.ui.theme.Theme

@Composable
fun BottomSheetBasics() {
    val sheet = rememberSheetState(
        detents = listOf(
            SheetDetent.Hidden,
            SheetDetent.peek(140.dp),
            SheetDetent.Half,
            SheetDetent.Expanded,
        ),
        initialDetent = SheetDetent.peek(140.dp),
    )

    BottomSheet(
        state = sheet,
        // Controls that ride up with the sheet rather than being covered by
        // it — the map's "recentre" button is the case this is for.
        floatingControls = {
            IconButton(
                icon = Tabler.Outline.CurrentLocation,
                contentDescription = "Recentre",
                onClick = { recentre() },
                variant = ButtonVariant.Secondary,
            )
        },
    ) {
        // `sheetPeekAnchor` is what makes `peek` mean "as tall as this", so the
        // peek height follows the header instead of being a number to maintain.
        SheetHeader(modifier = Modifier.sheetPeekAnchor()) {
            +"Perth Underground"
            supporting { +"Platform 2 · Joondalup line" }
        }
        Departures()
    }
}

@Composable
fun FloatingControlsAtFullHeight() {
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
        initialDetent = SheetDetent.Half,
    )

    BottomSheet(
        state = sheet,
        floatingControls = {
            // What the sheet is showing: into its top when it is full.
            Button(
                onClick = { openStop("Perth Underground") },
                modifier = Modifier.atFullHeight(FloatingControlPlacement.Top),
                variant = ButtonVariant.Secondary,
            ) { +"Live · 2 min" }
            Spacer(Modifier.weight(1f))
            // Still at hand when it is full: beside the sheet where there is
            // room, at its foot where there isn't.
            Row(
                modifier = Modifier.atFullHeight(FloatingControlPlacement.beside()),
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            ) {
                IconButton(
                    icon = Tabler.Outline.Stack2,
                    contentDescription = "Layers",
                    onClick = { openLayers() },
                    variant = ButtonVariant.Secondary,
                )
                IconButton(
                    icon = Tabler.Outline.CurrentLocation,
                    contentDescription = "Recentre",
                    onClick = { recentre() },
                    variant = ButtonVariant.Secondary,
                )
            }
        },
    ) { padding ->
        // The padding grows at its foot by the buttons, once they are there,
        // so the last stop scrolls up from behind them.
        LazyColumn(contentPadding = padding) { stopRows() }
    }
}

@Composable
fun ModalBottomSheetBasics() {
    var open by remember { mutableStateOf(false) }

    Button(onClick = { open = true }) { +"Rename favourite" }

    ModalBottomSheet(visible = open, onDismissRequest = { open = false }) { safeArea ->
        SheetHeader {
            +"Rename favourite"
            supporting { +"Perth Underground" }
        }
        Column(
            modifier = Modifier
                .padding(
                    start = Theme.spacing.md,
                    end = Theme.spacing.md,
                    bottom = Theme.spacing.lg,
                )
                // The gesture bar, handed over rather than applied: a `Column`
                // takes it as padding, and a `LazyColumn` would take it as
                // `contentPadding` so its last row can scroll through the band.
                .padding(bottom = safeArea.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            Button(onClick = { save(); open = false }, modifier = Modifier.fillMaxWidth()) {
                +"Save"
            }
        }
    }
}

@Composable
fun SideSheetBasics() {
    var filtersOpen by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize()) {
        // The list stays the list: nothing is dimmed or blocked, so a filter
        // changed in the sheet is seen taking effect beside it.
        Departures()

        SideSheet(visible = filtersOpen, paneTitle = "Filters") {
            // No scrim to tap and no back gesture to catch — the app owns
            // `visible`, so the header's close button is how it goes away.
            SheetHeader(onClose = { filtersOpen = false }) { +"Filters" }
            Column(
                modifier = Modifier.padding(horizontal = Theme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            ) {
                Text("Only show routes that run in the next hour")
            }
        }
    }
}

@Composable
fun ModalSideSheetBasics() {
    var open by remember { mutableStateOf(false) }

    ModalSideSheet(
        visible = open,
        onDismissRequest = { open = false },
        side = SheetSide.End,
        // Given a back arrow, the sheet becomes a second level rather than a
        // dead end — the filters open, and closing them returns to the list.
        onBack = { open = false },
    ) {
        SheetHeader { +"Filters" }
        Column(
            modifier = Modifier.padding(horizontal = Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            Text("Only show routes that run in the next hour")
        }
    }
}

@Composable
fun SheetHeaderBasics() {
    SheetHeader(
        actions = {
            IconButton(
                icon = Tabler.Outline.Star,
                contentDescription = "Add to favourites",
                onClick = { save() },
            )
        },
    ) {
        +"Perth Underground"
        supporting { +"Platform 2 · Joondalup line" }
    }
}

@Composable
fun SheetHeaderBack() {
    // One sheet, two steps: the list, then one of its items.
    var stop by remember { mutableStateOf<String?>(null) }
    SheetHeader(onBack = if (stop != null) ({ stop = null }) else null) {
        +(stop ?: "Stops nearby")
    }
}

@Composable
fun DragHandleBasics() {
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.peek(140.dp), SheetDetent.Expanded),
        initialDetent = SheetDetent.peek(140.dp),
    )

    // Every sheet draws one already. Pass `dragHandle` only to replace it, or
    // `null` to take it away — a sheet with `draggable = false` should not
    // advertise a gesture it does not have.
    BottomSheet(state = sheet, dragHandle = { DragHandle(state = sheet) }) {
        SheetHeader(modifier = Modifier.sheetPeekAnchor()) { +"Perth Underground" }
        Departures()
    }
}

@Composable
fun BottomSheetSearchBar() {
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
        initialDetent = SheetDetent.parts(),
    )
    val query = rememberTextFieldState()

    BottomSheet(state = sheet) { padding ->
        // At the foot of what the sheet shows, whatever it is doing, as a
        // navigation bar is, with the sheet's inset round it and the list
        // fading out under it. Collapsed, it is all there is: the search, and
        // the account beside it.
        part(pin = SheetPartPin.Bottom) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(query, placeholder = "Search stops", modifier = Modifier.weight(1f))
                IconButton(onClick = {}, icon = Tabler.Outline.User, contentDescription = "Account")
            }
        }
        // The padding ends above it, so the last row scrolls out from behind
        // it. At the sides, the sheet's inset, the same as the field's.
        LazyColumn(
            // In the list's content padding, not on the list: as wide as the sheet,
            // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
            contentPadding = PaddingValues(
                start = BottomSheetDefaults.ContentPadding,
                top = padding.calculateTopPadding(),
                end = BottomSheetDefaults.ContentPadding,
                bottom = padding.calculateBottomPadding(),
            ),
        ) { stopRows() }
    }
}

@Composable
fun BottomSheetTopSearch() {
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
        initialDetent = SheetDetent.Half,
    )
    val query = rememberTextFieldState()

    BottomSheet(state = sheet) { padding ->
        // Under the handle, out of the scroll: the list starts below it and
        // scrolls up under it, fading as it goes.
        part(pin = SheetPartPin.Top) {
            SearchField(
                query,
                placeholder = "Search places",
                modifier = Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding),
            )
        }
        LazyColumn(
            // In the list's content padding, not on the list: as wide as the sheet,
            // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
            contentPadding = PaddingValues(
                start = BottomSheetDefaults.ContentPadding,
                top = padding.calculateTopPadding(),
                end = BottomSheetDefaults.ContentPadding,
                bottom = padding.calculateBottomPadding(),
            ),
        ) { stopRows() }
    }
}

@Composable
fun BottomSheetCollapsingSearch() {
    val sheet = rememberSheetState(
        detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
        initialDetent = SheetDetent.Half,
    )
    val query = rememberTextFieldState()

    BottomSheet(state = sheet) { padding ->
        val sheetParts = this
        LazyColumn(
            // In the list's content padding, not on the list: as wide as the sheet,
            // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
            contentPadding = PaddingValues(
                start = BottomSheetDefaults.ContentPadding,
                top = padding.calculateTopPadding(),
                end = BottomSheetDefaults.ContentPadding,
                bottom = padding.calculateBottomPadding(),
            ),
        ) {
            // The head of the list, scrolling with it. Collapse the sheet and it
            // is carried to the top while the stops fade away — from wherever
            // it had scrolled to, or fading in there if it was out of view — and
            // what was typed in it stays.
            item(key = "search") {
                sheetParts.part(pin = SheetPartPin.Collapsed) {
                    SearchField(
                        query,
                        placeholder = "Search stops",
                        modifier = Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding),
                    )
                }
            }
            stopRows()
        }
    }
}
