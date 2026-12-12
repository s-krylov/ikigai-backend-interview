package org.ikigaidigital

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class TimeDepositCalculator {
    fun updateBalance(xs: List<TimeDeposit>, asOfDate: LocalDate) {
        for (i in xs.indices) {
            var interest = 0.0
            val age = ChronoUnit.DAYS.between(xs[i].openedDate, asOfDate)
            if (age > 30) {
                if (xs[i].planType == "student") {
                    if (age < 366) {
                        interest += xs[i].balance * 0.03 / 12
                    }
                } else if (xs[i].planType == "premium") {
                    if (age > 45) {
                        interest += xs[i].balance * 0.05 / 12
                    }
                } else if (xs[i].planType == "basic") {
                    interest += xs[i].balance * 0.01 / 12
                }
            }
            val a2d = BigDecimal(interest).setScale(2, RoundingMode.HALF_UP)
            xs[i].balance += a2d.toDouble()
            if (interest > 0) xs[i].lastInterestAppliedDate = asOfDate
        }
    }
}
