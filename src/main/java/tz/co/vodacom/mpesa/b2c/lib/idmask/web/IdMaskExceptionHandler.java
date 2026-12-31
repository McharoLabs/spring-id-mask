package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns an {@link InvalidMaskedIdException} into {@code 400 Bad Request} with an RFC 9457 problem
 * body whose {@code detail} is the {@code @UnMask(message)}:
 *
 * <pre>{@code
 * {"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid user id","instance":"/users/abc"}
 * }</pre>
 *
 * <p>Registered automatically. Turn it off with {@code mcharolabs.id-mask.error-handler.enabled=false},
 * or replace it by declaring your own bean of this type, or by handling
 * {@code InvalidMaskedIdException} in a {@code @ControllerAdvice} with a higher precedence.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@RestControllerAdvice
@Order(IdMaskExceptionHandler.ORDER)
public class IdMaskExceptionHandler {

    /** Just above the default advice order, so it wins over catch-all handlers declared without an order. */
    public static final int ORDER = Ordered.LOWEST_PRECEDENCE - 1000;

    @ExceptionHandler(InvalidMaskedIdException.class)
    public ResponseEntity<ProblemDetail> handleInvalidMaskedId(InvalidMaskedIdException ex) {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage()));
    }
}
