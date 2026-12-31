package tz.co.vodacom.mpesa.b2c.lib.idmask.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Turns a masked string back into the numeric ID.
 *
 * <p>On a DTO field (request body):
 * <pre>{@code
 * public record TransferRequest(@UnMask(message = "Invalid account id") Long accountId) { }
 * }</pre>
 *
 * <p>On a controller parameter (path variable, request parameter, or a field of a
 * {@code @ModelAttribute} object):
 * <pre>{@code
 * @GetMapping("/users/{id}")
 * UserResponse get(@PathVariable @UnMask(message = "Invalid user id") Long id) { ... }
 * }</pre>
 *
 * <p>When the value cannot be unmasked, an
 * {@link tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException InvalidMaskedIdException} carrying
 * {@link #message()} is raised, and the request gets a {@code 400 Bad Request} whose {@code detail}
 * is that message.
 *
 * <p>Supported types: {@code Long}, {@code long}, {@code Integer}, {@code int}, and (on DTO fields
 * and request parameters) collections or arrays of them.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
public @interface UnMask {

    /** Message used as the error when the value is not a valid masked ID. */
    String DEFAULT_MESSAGE = "Invalid ID provided";

    /**
     * The error message returned to the client when unmasking fails. Never include the rejected
     * value here: the message is sent back in the response.
     */
    String message() default DEFAULT_MESSAGE;
}
