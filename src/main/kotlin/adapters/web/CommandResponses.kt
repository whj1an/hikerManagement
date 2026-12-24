// SEG3102 Project. Mark Chen, 300354734

package adapters.web

import application.common.CommandResult
import application.common.RejectionCode
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

/** Body of every rejected request, so the frontend can show `message` whatever the endpoint. */
data class ErrorResponse(val code: String, val message: String)

/** HTTP status of an application rejection. Shared by every controller. */
fun RejectionCode.httpStatus(): HttpStatus = when (this) {
    RejectionCode.UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED
    RejectionCode.FORBIDDEN -> HttpStatus.FORBIDDEN
    RejectionCode.NOT_FOUND -> HttpStatus.NOT_FOUND
    RejectionCode.CONFLICT -> HttpStatus.CONFLICT
    RejectionCode.INVALID_INPUT -> HttpStatus.BAD_REQUEST
    // Every other code is a business rule the request broke (deadline passed, out of season, ...).
    else -> HttpStatus.UNPROCESSABLE_ENTITY
}

/** Turns a command result into a response: the mapped value on success, an ErrorResponse otherwise. */
fun <T, R : Any> CommandResult<T>.toResponse(successStatus: HttpStatus = HttpStatus.OK, map: (T) -> R): ResponseEntity<Any> =
    when (this) {
        is CommandResult.Success -> ResponseEntity.status(successStatus).body(map(value))
        is CommandResult.Rejected -> rejection(code, message)
    }

fun rejection(code: RejectionCode, message: String): ResponseEntity<Any> =
    ResponseEntity.status(code.httpStatus()).body(ErrorResponse(code.name, message))

fun unauthenticated(): ResponseEntity<Any> = rejection(RejectionCode.UNAUTHENTICATED, "Authentication is required")
