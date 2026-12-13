package org.ikigaidigital.api

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.ikigaidigital.service.TimeDepositDetails
import org.ikigaidigital.service.TimeDepositService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/api/time-deposits")
@Tag(name = "Time deposits")
class TimeDepositController(
    private val timeDepositService: TimeDepositService
) {

    @GetMapping
    @Operation(summary = "Retrieve all time deposits")
    fun getTimeDeposits(): List<TimeDepositResponse> = timeDepositService.getTimeDeposits()
        .map(TimeDepositDetails::toResponse)

    @PutMapping("/balances")
    @Operation(summary = "Update the balances of all time deposits")
    fun updateBalances(
        @Parameter(description = "Balance date in YYYY-MM-DD format; defaults to today", example = "2024-02-16")
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        asOfDate: LocalDate?
    ): List<TimeDepositResponse> = timeDepositService.updateBalances(asOfDate ?: LocalDate.now())
        .map(TimeDepositDetails::toResponse)
}
