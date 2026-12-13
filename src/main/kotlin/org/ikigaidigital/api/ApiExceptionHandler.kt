package org.ikigaidigital.api

import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.ServletWebRequest
import org.springframework.web.context.request.WebRequest
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler
import java.net.URI
import java.time.LocalDate

@RestControllerAdvice
class ApiExceptionHandler : ResponseEntityExceptionHandler() {

    @ExceptionHandler(DataAccessException::class)
    fun handleDataAccess(exception: DataAccessException, request: WebRequest): ResponseEntity<Any> {
        log.error("Database operation failed while processing {}", requestPath(request), exception)
        return problem(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal server error",
            null,
            "INTERNAL_ERROR",
            request
        )
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(exception: Exception, request: WebRequest): ResponseEntity<Any> {
        log.error("Unexpected error while processing {}", requestPath(request), exception)
        return problem(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal server error",
            "Unexpected server error.",
            "INTERNAL_ERROR",
            request
        )
    }

    override fun handleExceptionInternal(
        exception: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest
    ): ResponseEntity<Any> {
        val invalidAsOfDate = exception is MethodArgumentTypeMismatchException &&
            exception.requiredType == LocalDate::class.java
        val code = when {
            invalidAsOfDate -> "INVALID_AS_OF_DATE"
            else -> HttpStatus.resolve(statusCode.value())?.name ?: "REQUEST_ERROR"
        }
        val detail = when {
            invalidAsOfDate -> "Invalid asOfDate. Expected YYYY-MM-DD."
            else -> (exception as? ErrorResponse)?.body?.detail ?: "The request could not be processed."
        }
        val title = HttpStatus.resolve(statusCode.value())?.reasonPhrase ?: "Request error"
        log.warn("Request rejected with {} while processing {}: {}", code, requestPath(request), detail)
        return problem(statusCode, title, detail, code, request, headers)
    }

    private fun problem(
        status: HttpStatusCode,
        title: String,
        detail: String?,
        code: String,
        request: WebRequest,
        headers: HttpHeaders = HttpHeaders()
    ): ResponseEntity<Any> {
        val path = requestPath(request)
        val problemDetail = ProblemDetail.forStatus(status).apply {
            this.title = title
            this.detail = detail
            instance = URI.create(path)
            setProperty("code", code)
        }
        return ResponseEntity.status(status)
            .headers(headers)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(problemDetail)
    }

    private fun requestPath(request: WebRequest): String =
        (request as? ServletWebRequest)?.request?.requestURI ?: "/"

    companion object {
        private val log = LoggerFactory.getLogger(ApiExceptionHandler::class.java)
    }
}
