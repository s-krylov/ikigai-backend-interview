package org.ikigaidigital.persistence

interface WithdrawalRepository {
    fun findAll(): List<Withdrawal>
}
