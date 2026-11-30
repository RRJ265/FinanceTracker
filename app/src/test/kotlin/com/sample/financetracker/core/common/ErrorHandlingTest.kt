package com.sample.financetracker.core.common

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class AppErrorTest {
    @Test
    fun keepsAppErrorsUntouched() {
        val error = AppError.Validation("bad")
        assertSame(error, error.toAppError())
    }

    @Test
    fun mapsIoFailuresToStorage() {
        assertTrue(IOException("disk").toAppError() is AppError.Storage)
    }

    @Test
    fun mapsEverythingElseToUnknown() {
        val mapped = IllegalStateException("boom").toAppError()
        assertTrue(mapped is AppError.Unknown)
        assertEquals("Something went wrong. Please try again.", mapped.message)
    }

    @Test
    fun suspendRunCatchingWrapsSuccessAndFailure() {
        assertEquals(5, suspendRunCatching { 5 }.getOrNull())
        assertTrue(suspendRunCatching { error("x") }.exceptionOrNull() is AppError.Unknown)
    }

    @Test
    fun suspendRunCatchingRethrowsCancellation() {
        try {
            suspendRunCatching { throw CancellationException("stop") }
            fail("expected cancellation")
        } catch (_: CancellationException) {
        }
    }
}

class GuardedTest {
    private val dispatcher = StandardTestDispatcher()

    @Test
    fun runGuardedReturnsResult() = runTest(dispatcher) {
        assertEquals(7, dispatcher.runGuarded { 7 })
    }

    @Test
    fun runGuardedMapsFailures() = runTest(dispatcher) {
        val failure = runCatching { dispatcher.runGuarded { throw IOException("io") } }.exceptionOrNull()
        assertTrue(failure is AppError.Storage)
    }

    @Test
    fun runGuardedPropagatesCancellation() = runTest(dispatcher) {
        val failure = runCatching { dispatcher.runGuarded { throw CancellationException("c") } }.exceptionOrNull()
        assertTrue(failure is CancellationException)
    }

    @Test
    fun guardedFlowMapsUpstreamErrors() = runTest(dispatcher) {
        val upstream = flow<Int> {
            emit(1)
            throw IOException("io")
        }
        val failure = runCatching { upstream.guardedOn(dispatcher).toList() }.exceptionOrNull()
        assertTrue(failure is AppError.Storage)
    }
}
