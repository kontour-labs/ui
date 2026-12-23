package io.kontour.ui.components.display

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** `design/fixtures/timelines.json`, which the Svelte library's `timeline.test.ts` and `timeline.spec.ts` read too. */
class TimelineFixtureTest {

    private val fixture = design("fixtures/timelines.json")

    private fun cases(name: String): List<Map<String, Any?>> =
        fixture[name].items<Any?>().map { it.entries() }.also { assertTrue(it.size > 1, "only ${it.size} $name") }

    private val Any?.count get() = (this as Number).toInt()
    private val Any?.length get() = (this as Number).toFloat()
    private val Any?.edges
        get() = items<Any?>().map { it.items<Any?>() }.map { (from, to, ink, owners, parent) ->
            LaneEdge(from.count, to.count, ink.count, owners.items<Any?>().map { it.count }, parent.count)
        }

    @Test
    fun aBranchIsInTheSameLane() {
        for (case in cases("histories")) {
            val commits = case["commits"].items<Any?>().map { it.items<Any?>() }
            val ids = commits.map { it[0] as String }
            val parents = commits.map { it[1].items<String>() }
            val graph = layOutLanes(ids, parents)
            assertEquals(case["width"].count, graph.width, "$case")
            assertEquals(case["nodes"].items<Any?>().map { it.count }, graph.rows.map { it.node }, "$case")
            for ((at, row) in graph.bentEarly().rows.withIndex()) {
                val (node, ink, incoming, passing, outgoing) = case["bent"].items<Any?>()[at].items<Any?>()
                assertEquals(node.count, row.node, "row $at of $case")
                assertEquals(ink.count, row.ink, "row $at of $case")
                assertEquals(incoming.edges, row.incoming, "row $at of $case")
                assertEquals(passing.edges, row.passing, "row $at of $case")
                assertEquals(outgoing.edges, row.outgoing, "row $at of $case")
            }
            val reached = reachedRows(ids, parents, case["reached"] as String)
            assertEquals(case["reachable"]?.items<Boolean>(), reached?.toList(), "$case")
        }
    }

    @Test
    fun aJourneyHasReachedTheSameStops() {
        for (case in cases("stops")) {
            case["at"].items<Any?>().map { it.entries() }.forEachIndexed { index, expected ->
                val at = assertNotNull(stopProgress(case["progress"].length, index, case["reversed"] as Boolean))
                assertEquals(expected["reached"], at.reached, "stop $index of $case")
                assertEquals(expected["here"], at.here, "stop $index of $case")
                assertEquals(expected["legPassed"].length, at.legPassed, 1e-4f, "stop $index of $case")
                assertEquals(expected["legBand"], at.legBand, "stop $index of $case")
            }
        }
    }

    @Test
    fun aLegsDotsAndDashesAreSpacedTheSame() {
        for (case in cases("spacing")) {
            val (run, stroke) = case["run"].length to case["stroke"].length
            fun end(name: String) = if (case[name] == "seam") RunEnd.Seam else RunEnd.Mark
            val dots = case["dots"].items<Any?>().map { it.length }.toFloatArray()
            assertContentEquals(dots, dotOffsets(run, stroke, end("end"), end("start")), 1e-3f, "$case")
            val dash = dashIntervals(run, stroke, end("end"), end("start"))
            val expected = case["dash"]?.items<Any?>()?.map { it.length }
            if (expected == null) assertNull(dash, "$case") else assertContentEquals(expected.toFloatArray(), assertNotNull(dash), 1e-3f, "$case")
        }
    }

    private fun assertContentEquals(expected: FloatArray, actual: FloatArray, within: Float, message: String) {
        assertEquals(expected.size, actual.size, message)
        for (at in expected.indices) assertEquals(expected[at], actual[at], within, "$at of $message")
    }
}
