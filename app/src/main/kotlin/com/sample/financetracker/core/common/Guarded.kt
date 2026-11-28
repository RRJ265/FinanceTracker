package com.sample.financetracker.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

fun <T> Flow<T>.guardedOn(dispatcher: CoroutineDispatcher): Flow<T> =
    catch { throw it.toAppError() }.flowOn(dispatcher)

suspend fun <T> CoroutineDispatcher.runGuarded(block: suspend () -> T): T = try {
    withContext(this) { block() }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    throw e.toAppError()
}
