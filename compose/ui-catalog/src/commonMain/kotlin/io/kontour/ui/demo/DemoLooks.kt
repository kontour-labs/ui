package io.kontour.ui.demo

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.Theme

/**
 * Colours to try a `colour` parameter with, all of them the theme's.
 *
 * `Default` is the parameter left alone, which each component answers for
 * itself.
 */
enum class DemoColour(val written: String) {
    Default("Color.Unspecified"),
    Accent("Theme.colours.accent.solid"),
    AccentContainer("Theme.colours.accent.container"),
    Success("Theme.colours.success.solid"),
    Danger("Theme.colours.danger.solid"),
    Sunken("Theme.colours.surfaceSunken"),
    ;

    /** This colour, or [default] where nothing is to be passed. */
    @Composable
    fun or(default: Color): Color = when (this) {
        Default -> default
        Accent -> Theme.colours.accent.solid
        AccentContainer -> Theme.colours.accent.container
        Success -> Theme.colours.success.solid
        Danger -> Theme.colours.danger.solid
        Sunken -> Theme.colours.surfaceSunken
    }
}

/** A knob for a colour parameter. */
internal fun colourKnob(label: String, param: String) =
    Knob.Choice(label, DemoColour.entries.toList(), param = param, write = { it.written })

/** Shapes to try a `shape` parameter with, from square to round. */
enum class DemoShape(val written: String) {
    Default("null"),

    /** No rounding, which shows on what is too short for the others to differ on, such as a tag. */
    Square("RoundedCornerShape(0.dp)"),
    Small("Theme.shapes.small"),
    Medium("Theme.shapes.medium"),
    Container("Theme.shapes.container"),
    Pill("Theme.shapes.pill"),
    ;

    /** This shape, or [default] where nothing is to be passed. */
    @Composable
    fun or(default: CornerBasedShape): CornerBasedShape = when (this) {
        Default -> default
        Square -> RoundedCornerShape(0.dp)
        Small -> Theme.shapes.small
        Medium -> Theme.shapes.medium
        Container -> Theme.shapes.container
        Pill -> Theme.shapes.pill
    }
}

/** A knob for a shape parameter. */
internal fun shapeKnob(label: String = "Shape", param: String = "shape") =
    Knob.Choice(label, DemoShape.entries.toList(), param = param, write = { it.written })
