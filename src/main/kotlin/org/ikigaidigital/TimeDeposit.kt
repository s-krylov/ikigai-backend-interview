package org.ikigaidigital

import java.time.LocalDate

data class TimeDeposit(
    val id: Int,
    val planType: String,
    var balance: Double,
    val openedDate: LocalDate,
    var lastInterestAppliedDate: LocalDate? = null
)
