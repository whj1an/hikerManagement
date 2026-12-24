// SEG3102 Project. Haojian Wang, 300411829

package adapters.web

import application.common.RejectionCode
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

// Bad input gets a 400 with an ErrorResponse, instead of a 500 server error. Used by every controller.
@RestControllerAdvice
class WebExceptionHandler {
    // The JSON body could not be read (missing field, wrong enum value, bad date).
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun unreadable(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        val body = ErrorResponse(RejectionCode.INVALID_INPUT.name, "Malformed request body")
        return ResponseEntity.badRequest().body(body)
    }

    // A check in the domain failed.
    @ExceptionHandler(IllegalArgumentException::class)
    fun invalid(e: IllegalArgumentException): ResponseEntity<ErrorResponse> {
        val body = ErrorResponse(RejectionCode.INVALID_INPUT.name, e.message ?: "Invalid request")
        return ResponseEntity.badRequest().body(body)
    }
}
