package com.sample.financetracker.data.repository

import com.sample.financetracker.core.common.IoDispatcher
import com.sample.financetracker.core.common.guardedOn
import com.sample.financetracker.core.common.runGuarded
import com.sample.financetracker.data.local.db.TransactionDao
import com.sample.financetracker.data.local.db.TransactionEntity
import com.sample.financetracker.data.mapper.toDomain
import com.sample.financetracker.data.mapper.toEntity
import com.sample.financetracker.domain.model.Transaction
import com.sample.financetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) : TransactionRepository {
    override fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        dao.observeBetween(startMillis, endMillis).mapEntities()

    override fun observeRecent(limit: Int): Flow<List<Transaction>> = dao.observeRecent(limit).mapEntities()

    override fun observeNetBalanceBefore(endMillis: Long): Flow<Long> =
        dao.observeNetBalanceBefore(endMillis).guardedOn(io)

    override suspend fun add(transaction: Transaction) = io.runGuarded { dao.insert(transaction.toEntity()) }

    override suspend fun delete(transaction: Transaction) = io.runGuarded { dao.delete(transaction.toEntity()) }

    private fun Flow<List<TransactionEntity>>.mapEntities() =
        map { rows -> rows.map { it.toDomain() } }.guardedOn(io)
}
