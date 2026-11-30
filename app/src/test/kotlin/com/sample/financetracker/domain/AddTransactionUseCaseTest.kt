package com.sample.financetracker.domain

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.model.TransactionType
import com.sample.financetracker.testing.FakeTransactionRepository
import com.sample.financetracker.domain.usecase.AddTransactionUseCase
import com.sample.financetracker.domain.usecase.DeleteTransactionUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AddTransactionUseCaseTest {
    private fun transaction(amountPaise: Long = 12_500, category: String = "Food", note: String = "  lunch ") =
        Transaction(type = TransactionType.EXPENSE, amountPaise = amountPaise, category = category, note = note, dateMillis = 1L)

    @Test
    fun savesValidTransactionWithTrimmedNote() = runTest {
        val repository = FakeTransactionRepository()
        val result = AddTransactionUseCase(repository)(transaction())
        assertTrue(result.isSuccess)
        assertEquals("lunch", repository.added.single().note)
    }

    @Test
    fun rejectsInvalidInputWithoutTouchingStorage() = runTest {
        val repository = FakeTransactionRepository()
        val useCase = AddTransactionUseCase(repository)
        listOf(transaction(amountPaise = 0), transaction(category = " "), transaction(note = "x".repeat(101))).forEach {
            assertTrue(useCase(it).exceptionOrNull() is AppError.Validation)
        }
        assertTrue(repository.added.isEmpty())
    }

    @Test
    fun mapsStorageFailuresToAppErrors() = runTest {
        val result = AddTransactionUseCase(FakeTransactionRepository(failure = IOException("disk full")))(transaction())
        assertTrue(result.exceptionOrNull() is AppError.Storage)
    }

    @Test
    fun deleteDelegatesToRepository() = runTest {
        val repository = FakeTransactionRepository()
        assertTrue(DeleteTransactionUseCase(repository)(transaction()).isSuccess)
        assertEquals(1, repository.deleted.size)
    }
}
