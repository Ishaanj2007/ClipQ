package com.ishaan.clipq.domain.queue

import com.ishaan.clipq.data.models.QueueStatus
import com.ishaan.clipq.domain.timer.ClipboardWriteResult
import com.ishaan.clipq.domain.timer.ClipboardWriter
import com.ishaan.clipq.domain.timer.MonotonicClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueTimerEngineTest {

    private class RecordingClipboardWriter(
        private val clock: MonotonicClock,
        private val failOnEntryIndex: Int? = null
    ) : ClipboardWriter {
        data class WriteEvent(val text: String, val elapsedMs: Long)

        val events = mutableListOf<WriteEvent>()
        private var attempts = 0

        override fun copy(text: String): ClipboardWriteResult {
            val index = attempts++
            if (failOnEntryIndex != null && index == failOnEntryIndex) {
                return ClipboardWriteResult.Failure("Blocked by OS")
            }
            events.add(WriteEvent(text = text, elapsedMs = clock.elapsedRealtimeMs()))
            return ClipboardWriteResult.Success
        }
    }

    private fun TestScope.createClock(): MonotonicClock = MonotonicClock { testScheduler.currentTime }

    @Test
    fun `start waits full interval before copying first entry with zero immediate clipboard writes`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            val entries = listOf("Ishaan@123", "AnotherUser", "Username123", "Example_User")
            val started = engine.start(entries, 3_000L)
            assertTrue(started)

            runCurrent()
            // Critical requirement: NOTHING copied immediately on Start
            assertEquals(0, writer.events.size)
            assertEquals(QueueStatus.RUNNING, engine.state.value.status)
            assertEquals(0, engine.state.value.copiedCount)

            // Just before 3000ms: still nothing copied
            advanceTimeBy(2_999L)
            runCurrent()
            assertEquals(0, writer.events.size)
            assertTrue(engine.state.value.remainingMs in 1L..100L)

            // At exactly 3000ms: first entry copied
            advanceTimeBy(1L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals("Ishaan@123", writer.events[0].text)
            assertEquals(3_000L, writer.events[0].elapsedMs)

            // Subsequent entries at 6000ms, 9000ms, 12000ms
            advanceTimeBy(3_000L)
            runCurrent()
            assertEquals("AnotherUser", writer.events[1].text)
            assertEquals(6_000L, writer.events[1].elapsedMs)

            advanceTimeBy(3_000L)
            runCurrent()
            assertEquals("Username123", writer.events[2].text)
            assertEquals(9_000L, writer.events[2].elapsedMs)

            advanceTimeBy(3_000L)
            runCurrent()
            assertEquals("Example_User", writer.events[3].text)
            assertEquals(12_000L, writer.events[3].elapsedMs)

            // Automatically completes and stops
            assertEquals(QueueStatus.COMPLETED, engine.state.value.status)
            assertEquals(4, engine.state.value.copiedCount)
            assertEquals(0L, engine.state.value.remainingMs)
        }

    @Test
    fun `millisecond interval precision copies at exact 3500ms increments`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("first", "second"), 3_500L)
            runCurrent()
            assertEquals(0, writer.events.size)

            advanceTimeBy(3_499L)
            runCurrent()
            assertEquals(0, writer.events.size)

            advanceTimeBy(1L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals("first", writer.events[0].text)
            assertEquals(3_500L, writer.events[0].elapsedMs)

            advanceTimeBy(3_500L)
            runCurrent()
            assertEquals(2, writer.events.size)
            assertEquals("second", writer.events[1].text)
            assertEquals(7_000L, writer.events[1].elapsedMs)
            assertEquals(QueueStatus.COMPLETED, engine.state.value.status)
        }

    @Test
    fun `pause preserves remaining time and resume continues without restarting or duplicating`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("one", "two"), 5_000L)
            runCurrent()

            // Advance 2,000ms -> 3,000ms remaining before "one"
            advanceTimeBy(2_000L)
            runCurrent()
            engine.pause()
            assertEquals(QueueStatus.PAUSED, engine.state.value.status)
            assertEquals(3_000L, engine.state.value.remainingMs)
            assertEquals(0, writer.events.size)

            // Wait 15 seconds while paused -> nothing must copy
            advanceTimeBy(15_000L)
            runCurrent()
            assertEquals(0, writer.events.size)
            assertEquals(3_000L, engine.state.value.remainingMs)

            // Resume -> should copy "one" after 3,000ms (not 5,000ms)
            engine.resume()
            runCurrent()
            assertEquals(QueueStatus.RUNNING, engine.state.value.status)

            advanceTimeBy(2_999L)
            runCurrent()
            assertEquals(0, writer.events.size)

            advanceTimeBy(1L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals("one", writer.events[0].text)
            assertEquals(20_000L, writer.events[0].elapsedMs)

            // Next entry uses full 5,000ms interval -> at 25,000ms
            advanceTimeBy(5_000L)
            runCurrent()
            assertEquals(2, writer.events.size)
            assertEquals("two", writer.events[1].text)
            assertEquals(25_000L, writer.events[1].elapsedMs)
            assertEquals(QueueStatus.COMPLETED, engine.state.value.status)
        }

    @Test
    fun `skipNext immediately copies next entry and starts fresh interval for subsequent entry`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("alpha", "beta", "gamma"), 4_000L)
            runCurrent()

            advanceTimeBy(1_200L)
            runCurrent()
            assertEquals(0, writer.events.size)

            // Explicit Skip Next at t=1200ms copies "alpha" immediately
            engine.skipNext()
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals("alpha", writer.events[0].text)
            assertEquals(1_200L, writer.events[0].elapsedMs)
            assertEquals(4_000L, engine.state.value.remainingMs)

            // Fresh 4,000ms interval for "beta" -> fires at t=5200ms
            advanceTimeBy(3_999L)
            runCurrent()
            assertEquals(1, writer.events.size)

            advanceTimeBy(1L)
            runCurrent()
            assertEquals(2, writer.events.size)
            assertEquals("beta", writer.events[1].text)
            assertEquals(5_200L, writer.events[1].elapsedMs)

            // Skip final entry completes queue immediately
            engine.skipNext()
            runCurrent()
            assertEquals(3, writer.events.size)
            assertEquals("gamma", writer.events[2].text)
            assertEquals(QueueStatus.COMPLETED, engine.state.value.status)
        }

    @Test
    fun `stop cancels scheduling and prevents future clipboard writes`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("alpha", "beta"), 2_000L)
            runCurrent()

            advanceTimeBy(1_000L)
            runCurrent()
            engine.stop()
            assertEquals(QueueStatus.IDLE, engine.state.value.status)

            advanceTimeBy(10_000L)
            runCurrent()
            assertEquals(0, writer.events.size)
        }

    @Test
    fun `repeated start calls cancel prior scheduler preventing duplicate concurrent jobs`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("old_1", "old_2"), 1_000L)
            runCurrent()
            advanceTimeBy(500L)
            runCurrent()

            // Restart with new queue before old job fires
            engine.start(listOf("new_1", "new_2"), 2_000L)
            runCurrent()

            // Advance past old deadline (t=1000ms) -> old_1 must NEVER be copied
            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(0, writer.events.size)

            // Advance to new deadline (t=2500ms) -> only new_1 copied once
            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals("new_1", writer.events[0].text)

            advanceTimeBy(2_000L)
            runCurrent()
            assertEquals(2, writer.events.size)
            assertEquals("new_2", writer.events[1].text)
            assertEquals(QueueStatus.COMPLETED, engine.state.value.status)
        }

    @Test
    fun `rejects empty queue and invalid intervals safely`() = runTest(StandardTestDispatcher()) {
        val clock = createClock()
        val writer = RecordingClipboardWriter(clock)
        val engine = QueueTimerEngine(this, clock, writer)

        assertFalse(engine.start(emptyList(), 1_000L))
        assertFalse(engine.start(listOf("user"), 0L))
        assertFalse(engine.start(listOf("user"), 50L))
        assertEquals(QueueStatus.IDLE, engine.state.value.status)
    }

    @Test
    fun `handles clipboard write failure transparently without reporting success`() =
        runTest(StandardTestDispatcher()) {
            val clock = createClock()
            val writer = RecordingClipboardWriter(clock, failOnEntryIndex = 1)
            val engine = QueueTimerEngine(this, clock, writer, uiTickMs = 100L)

            engine.start(listOf("first", "second", "third"), 1_000L)
            runCurrent()

            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals(QueueStatus.RUNNING, engine.state.value.status)

            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(1, writer.events.size)
            assertEquals(QueueStatus.ERROR, engine.state.value.status)
            assertEquals(2, engine.state.value.failedEntryNumber)
            assertEquals("Blocked by OS", engine.state.value.lastErrorMessage)
        }
}
