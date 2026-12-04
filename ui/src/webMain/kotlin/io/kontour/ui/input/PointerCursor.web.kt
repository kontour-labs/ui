package io.kontour.ui.input

import androidx.compose.ui.input.pointer.PointerIcon

/**
 * The browser's own cursors, by their CSS keyword.
 *
 * Every [Cursor] has one, so the web draws the real shape for all ten: `col-resize`
 * over a pane splitter, `grab` over a scrollbar thumb, `progress` over work that
 * leaves the page usable.
 *
 * This file used to return null for everything, on the strength of a note saying
 * Compose kept its CSS cursor `internal`. The class is internal; the way to make
 * one is not. `PointerIcon.fromKeyword` is public, and was found by reading the
 * published klib rather than the source a note had been written from — the same
 * mistake, once removed, that the common file's post-mortem is about.
 *
 * `fromKeyword` was marked experimental, and the opt-in is taken here and nowhere
 * else. If a Compose upgrade renames it, this file stops compiling rather than
 * the web quietly losing its cursors, and the common fallback to the nearest of
 * the four shapes is still there to fall back to. Compose 1.13 did rename it, to
 * `PointerIcon(keyword)`, which is stable and needs no opt-in, and this is where
 * that was caught (2026-12-04, 0.5.7).
 */
internal actual fun platformPointerIcon(cursor: Cursor): PointerIcon? = when (cursor) {
    Cursor.ResizeColumn -> ResizeColumnIcon
    Cursor.ResizeRow -> ResizeRowIcon
    Cursor.Grab -> GrabIcon
    Cursor.Grabbing -> GrabbingIcon
    Cursor.NotAllowed -> NotAllowedIcon
    Cursor.Progress -> ProgressIcon
    // Compose's own, the same on every platform.
    Cursor.Default, Cursor.Pointer, Cursor.Text, Cursor.Crosshair -> null
}

// Made once rather than per call: `pointerCursor` runs in composition.
private val ResizeColumnIcon by lazy { PointerIcon("col-resize") }
private val ResizeRowIcon by lazy { PointerIcon("row-resize") }
private val GrabIcon by lazy { PointerIcon("grab") }
private val GrabbingIcon by lazy { PointerIcon("grabbing") }
private val NotAllowedIcon by lazy { PointerIcon("not-allowed") }
private val ProgressIcon by lazy { PointerIcon("progress") }

internal actual val platformHasCursor: Boolean = true
