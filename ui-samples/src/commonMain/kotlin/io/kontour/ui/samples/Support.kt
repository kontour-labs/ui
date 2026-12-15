package io.kontour.ui.samples

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.listSection

/**
 * Stand-ins for the caller's own code.
 *
 * Every example on the documentation pages compiles, so every name in one has to
 * resolve — including the things that are obviously not the library's: the
 * action a button runs, the rows a list holds, the screen a route opens.
 *
 * Inventing a plausible view model per page would be more code than the samples
 * and would be the first thing a reader tried to understand. So they are these
 * instead: named for what they do, and never shown.
 *
 * ### Everything here is `internal`, and that is what keeps it out of the docs
 *
 * `sync-samples.py` reads only **public top-level functions** as samples. That
 * is the whole rule separating an example from its scaffolding, and it also
 * powers the check that fires when a sample is compiled but no page shows it —
 * which would otherwise report every helper in this file.
 */

internal fun plan() = Unit
internal fun delete() = Unit
internal fun dismiss() = Unit
internal fun add() = Unit
internal fun newTrip() = Unit
internal fun back() = Unit
internal fun start() = Unit
internal fun zoomIn() = Unit
internal fun zoomOut() = Unit
internal fun recentre() = Unit
internal fun openLayers() = Unit
internal fun save() = Unit
internal fun nearby() = Unit
internal fun saveAndClose() = Unit
internal fun saveCopy() = Unit
internal fun showTour() = Unit
/** How many times the app has been opened, as the app itself keeps count. */
internal val launches = 4
internal fun forgot() = Unit

/** A colour the app is holding for something the reader named. */
internal var label: Color = Color(0xFF43A047)
/** A line's colour, as a transit feed hands it over. */
internal val routeColour: Color = Color(0xFF1B5E20)
internal fun explain() = Unit
internal fun replacements() = Unit

/** Someone a trip can be booked for, where a sample needs a person to pick. */
internal class Rider(val name: String, val home: String)

/** The people a trip can be booked for, where a sample needs a few of them. */
internal val household = listOf(
    Rider("Ana Lima", "Perth Underground"),
    Rider("Sam Okafor", "Elizabeth Quay"),
    Rider("Kai Tanaka", "Fremantle"),
)

/** A handful of them, where a sample needs a list to iterate. */
internal val stops = listOf(Stop("Perth Underground", 4), Stop("Elizabeth Quay", 3))
internal fun refresh() = Unit
internal fun openStop(name: String) = Unit
internal fun open(title: String) = Unit
internal fun remove(name: String) = Unit
internal fun rename(name: String) = Unit

/** The account a destructive sample is about. */
internal val account = Account(email = "sam@example.com")
internal class Account(val email: String)
internal fun deleteAccount() = Unit
internal fun pin(name: String) = Unit

/** Rows, where a sample needs a list to be about something other than the list. */
internal fun LazyListScope.stopRows() {
    listSection(List(3) { it }) { index, position ->
        ListItem(position = position) { +"Stop ${index + 1}" }
    }
}

/** The screen behind an overlay, where a sample needs one to sit over. */
@Composable
internal fun Screen() = Unit

/** A map of the routes, where a sample needs something to pinch. */
@Composable
internal fun RouteMap() = Unit

/** The opening of a landing or onboarding page, where a sample needs one. */
@Composable
internal fun Hero(modifier: Modifier = Modifier) = Unit

/** A photograph of a place, where a sample needs a picture. */
@Composable
internal fun StopPhoto(modifier: Modifier = Modifier) = Unit

/** One of a place's photographs, by name, where a sample needs several. */
@Composable
internal fun StopPhoto(name: String, modifier: Modifier = Modifier) = Unit

/** The two things a rider reports about a stop, where a menu needs entries. */
internal fun report() = Unit
internal fun suggest() = Unit

/** The body of a sheet, where the sheet rather than its contents is the subject. */
@Composable
internal fun Departures() = Unit

/** A page's header, where its fading rather than its content is the subject. */
@Composable
internal fun HeroHeader(modifier: Modifier = Modifier) = Unit

/** How far a page scrolls before its header has faded out. */
internal const val FadeDistancePx = 300f

/** A departure that has not arrived yet, for the redaction example. */
internal class Departure(val name: String, val detail: String)

/** Null while it loads, which is the state the example is about. */
internal val departures: List<Departure>? = null

/** A commit, for the history example: newest first, each naming its parents. */
internal class Commit(val sha: String, val message: String, val author: String, val parents: List<String>)

internal val commits = listOf(
    Commit("e41", "Merge feature/maps", "Sam", listOf("c32", "b17")),
    Commit("b17", "Map tiles", "Kai", listOf("a09")),
    Commit("c32", "Fix stop search", "Ari", listOf("a09")),
    Commit("a09", "Add journey planner", "Sam", emptyList()),
)

internal fun openCommit(commit: Commit) = Unit

/** A year of trips a day, for the activity calendar example. */
internal val tripsByDay: Map<kotlinx.datetime.LocalDate, Int> = emptyMap()

/** Days off, and days away, for the activity calendar's marks. */
internal val publicHolidays: Set<kotlinx.datetime.LocalDate> = emptySet()
internal val flights: Map<kotlinx.datetime.LocalDate, String> = emptyMap()

/** A service on a departure board, for the table example. */
internal class Service(val route: String, val destination: String, val time: String)

internal val services = listOf(
    Service("950", "Elizabeth Quay", "8:12"),
    Service("T1", "Fremantle", "8:15"),
    Service("103", "Joondalup", "8:21"),
)

internal fun openService(service: Service) = Unit

/** A story with a cover picture, as the remote-image recipe shows one. */
internal class Story(val coverUrl: String, val coverDescription: String)

internal val story = Story("https://example.com/covers/perth-at-night.jpg", "Perth's skyline across the river at night")

/**
 * Coil 3's `SubcomposeAsyncImage`, standing in for it: its name, and the
 * parameters the remote-image recipe on the aspect-ratio box's page passes, in
 * Coil's shapes — a `loading` and an `error` each given the request's state —
 * drawing nothing. The library takes no image loader, so the samples cannot
 * either; in an app the call resolves to Coil's.
 */
@Composable
internal fun SubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    loading: @Composable (state: Any) -> Unit = {},
    error: @Composable (state: Any) -> Unit = {},
    contentScale: ContentScale = ContentScale.Fit,
) {
    Box(modifier)
}

/** A recorded ride, for the scrubber's example: its length and its legs. */
internal class Leg(val start: Float, val end: Float, val colour: androidx.compose.ui.graphics.Color, val name: String)
internal object ride {
    val seconds = 3_600f
    val legs = listOf(Leg(0f, 900f, androidx.compose.ui.graphics.Color.Red, "Climb"), Leg(960f, 2_400f, androidx.compose.ui.graphics.Color.Blue, "Descent"))
    val kilometreMarks = listOf(600f, 1_200f, 1_800f, 2_400f, 3_000f)
}
internal fun clock(seconds: Float): String = "${seconds.toInt() / 60} min"
