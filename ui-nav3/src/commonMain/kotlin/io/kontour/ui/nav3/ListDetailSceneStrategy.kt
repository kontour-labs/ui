package io.kontour.ui.nav3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import io.kontour.ui.adaptive.ListDetailPaneScaffold
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.adaptive.PaneFocus
import io.kontour.ui.adaptive.PaneScaffoldDefaults
import io.kontour.ui.motion.LocalPageBack
import io.kontour.ui.motion.rememberPageBack

/**
 * A list beside its detail when the window has room, and Navigation 3's own
 * single pane when it does not.
 *
 * ```kotlin
 * val backStack = remember { mutableStateListOf<Any>(Stops) }
 *
 * NavDisplay(
 *     backStack = backStack,
 *     onBack = { backStack.removeLastOrNull() },
 *     sceneStrategies = listOf(rememberListDetailSceneStrategy()),
 *     entryProvider = entryProvider {
 *         entry<Stops>(metadata = listPane()) { StopList(onOpen = { backStack += it }) }
 *         entry<Stop>(metadata = detailPane()) { StopDetail(it) }
 *     },
 * )
 * ```
 *
 * The layout is [ListDetailPaneScaffold]'s, unchanged; this is the part that
 * reads a back stack. Mark the list's entry with [listPane] and each detail's
 * with [detailPane], and a wide window shows the top detail beside the nearest
 * list below it. A narrow one gets `null` from here, and the next strategy —
 * by default Navigation 3's single pane — shows the top entry alone, which is the
 * whole of "one pane on a phone" and needs no code.
 *
 * **Picking another detail is not a new scene.** The scene is keyed on the
 * *list's* entry, so moving from one stop to the next changes what is inside one
 * scene and `NavDisplay` animates nothing but the detail's own content. Keyed on
 * the detail, every selection would slide the whole two-pane layout out and back.
 *
 * **Back is the back stack's.** A detail pushed over a list pops to the list —
 * alone on two panes, with the placeholder beside it — exactly as it pops on one.
 *
 * @param twoPane Whether there is room for both. Read here, at composition,
 *   because `calculateScene` is not a composable and cannot read the window
 *   itself. Width alone, as the scaffold's own default is.
 * @param listWeight How much of the width the list takes.
 * @param resizable Put a handle between the panes that can be dragged.
 * @param showDivider A hairline between the panes when they are not resizable.
 */
@Composable
fun <T : Any> rememberListDetailSceneStrategy(
    twoPane: Boolean = LocalWindowSizeClass.current.width.hasRoomForTwoPanes,
    listWeight: Float = PaneScaffoldDefaults.ListWeight,
    resizable: Boolean = false,
    showDivider: Boolean = true,
): SceneStrategy<T> = remember(twoPane, listWeight, resizable, showDivider) {
    ListDetailSceneStrategy(twoPane, listWeight, resizable, showDivider)
}

/**
 * Marks an entry as the list of a list-detail pair.
 *
 * @param detailPlaceholder What stands in the detail pane when the list is on
 *   top of the stack and there is room for two — "Pick a stop" rather than an
 *   empty half of the window. Nothing, when null. Its `pageBack()` goes back
 *   from the list, and the list's own is null, so a top bar with a back button
 *   goes here: `TopBar(onBack = pageBack()) { +"Stops" }`.
 */
fun listPane(detailPlaceholder: (@Composable () -> Unit)? = null): Map<String, Any> =
    mapOf(ListPaneKey to ListPaneRole(detailPlaceholder))

/** Marks an entry as a detail, shown beside the nearest [listPane] below it. */
fun detailPane(): Map<String, Any> = mapOf(DetailPaneKey to DetailPaneRole)

/** Namespaced, so they cannot collide with another library's metadata. */
internal const val ListPaneKey = "io.kontour.ui.nav3.listPane"
internal const val DetailPaneKey = "io.kontour.ui.nav3.detailPane"

/**
 * The list's role, holding its placeholder.
 *
 * A class rather than the lambda itself, because a metadata map cannot hold a
 * null and "no placeholder" still has to say "this is a list".
 *
 * **Equal to every other list role**, placeholder or not, as
 * [ListDetailScene] already is. `NavDisplay` compares entries, and so scenes,
 * by their metadata, and an app that reads its own back stack builds its
 * entries again on every push and pop, with a new role each time. Equal only
 * to itself, the role made the scene a pop settled on unequal to the one a
 * back gesture had carried all the way in: the same key, so the same slot, now
 * told it was not the target — and the page under the gesture went back
 * toward where it enters from and came in again, *"snaps back to being like
 * 75% complete and then does the end of the animation again"*.
 */
internal class ListPaneRole(val placeholder: (@Composable () -> Unit)?) {
    override fun equals(other: Any?): Boolean = other is ListPaneRole

    override fun hashCode(): Int = ListPaneRole::class.hashCode()
}

internal object DetailPaneRole

internal class ListDetailSceneStrategy<T : Any>(
    private val twoPane: Boolean,
    private val listWeight: Float,
    private val resizable: Boolean,
    private val showDivider: Boolean,
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!twoPane) return null
        val top = entries.lastOrNull() ?: return null
        val layout = PaneLayout(listWeight, resizable, showDivider)

        (top.metadata[ListPaneKey] as? ListPaneRole)?.let { role ->
            return ListDetailScene(
                list = top,
                detail = null,
                placeholder = role.placeholder,
                previousEntries = entries.dropLast(1),
                layout = layout,
                onBack = onBack,
            )
        }

        if (!top.isDetail) return null
        val listAt = entries.indexOfLast { it.metadata[ListPaneKey] is ListPaneRole }
        if (listAt < 0) return null
        // Only through details. A settings screen pushed between the list and a
        // detail is a screen of its own, and pairing across it would hide it
        // without its having been popped.
        if (!entries.subList(listAt + 1, entries.size).all { it.isDetail }) return null
        val list = entries[listAt]
        return ListDetailScene(
            list = list,
            detail = top,
            placeholder = (list.metadata[ListPaneKey] as ListPaneRole).placeholder,
            previousEntries = entries.dropLast(1),
            layout = layout,
            onBack = onBack,
        )
    }
}

private val NavEntry<*>.isDetail: Boolean get() = metadata[DetailPaneKey] == DetailPaneRole

/** The three values a two-pane scene is laid out with, compared as values. */
internal data class PaneLayout(
    val weight: Float,
    val resizable: Boolean,
    val showDivider: Boolean,
)

/**
 * The list and, if there is one, its detail.
 *
 * `equals` covers what `NavDisplay` needs to decide whether the scene changed —
 * the key, the entries and the layout — and **not** [onBack] or the
 * placeholder, which are fresh lambdas every time the strategy runs. A scene
 * that compared them would be a new scene on every recomposition.
 */
internal class ListDetailScene<T : Any>(
    private val list: NavEntry<T>,
    private val detail: NavEntry<T>?,
    private val placeholder: (@Composable () -> Unit)?,
    override val previousEntries: List<NavEntry<T>>,
    private val layout: PaneLayout,
    private val onBack: () -> Unit,
) : Scene<T> {

    override val key: Any = list.contentKey

    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)

    override val content: @Composable () -> Unit = {
        // Back from a detail stays inside the detail pane: the list does not
        // move, and the key of this scene does not change, so `NavDisplay`
        // would not animate it. The scene answers first while it has a detail.
        val back = rememberSceneBack(enabled = detail != null, onBack = onBack)
        // `pageBack()`: back from the detail pops it, through the handler above.
        // **The list never has one on two panes**, whether a detail or the
        // placeholder is beside it: the trailing pane is where the top bar with
        // a back button goes, so the back from the list — the page's own —
        // is the placeholder's. Until 0.5.8 the list kept the page's back
        // while the placeholder showed, and an app that put its bar on the
        // placeholder had no back to give it. One pane is Navigation 3's own
        // and never builds this scene, so a phone is as it was.
        val page = LocalPageBack.current
        val toList = rememberPageBack(enabled = detail != null, fallback = onBack)
        ListDetailPaneScaffold(
            // Irrelevant on two panes, which is the only way this scene exists;
            // stated so the reader does not have to know that.
            focus = if (detail == null) PaneFocus.List else PaneFocus.Detail,
            onBack = onBack,
            list = {
                CompositionLocalProvider(LocalPageBack provides null) { list.Content() }
            },
            detail = {
                Box(Modifier.fillMaxSize().paneBackMotion(back)) {
                    if (detail != null) {
                        CompositionLocalProvider(LocalPageBack provides toList) { detail.Content() }
                    } else {
                        CompositionLocalProvider(LocalPageBack provides page) { placeholder?.invoke() }
                    }
                }
            },
            twoPane = true,
            listWeight = layout.weight,
            resizable = layout.resizable,
            showDivider = layout.showDivider,
        )
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is ListDetailScene<*> &&
            key == other.key &&
            entries == other.entries &&
            previousEntries == other.previousEntries &&
            layout == other.layout

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entries.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + layout.hashCode()
        return result
    }

    override fun toString(): String = "ListDetailScene(key=$key, entries=$entries)"
}
