package tz.co.vodacom.mpesa.b2c.lib.idmask.exception;

/**
 * A value could not be unmasked: it is not a string produced by this application's masker
 * (wrong salt, tampered, truncated, or not a masked ID at all).
 *
 * <p>The message is safe to return to clients: it is the {@code @UnMask(message)} text and never
 * contains the rejected value. In a Spring MVC application this becomes a {@code 400 Bad Request}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class InvalidMaskedIdException extends IdMaskException {

    public InvalidMaskedIdException(String message) {
        super(message);
    }

    public InvalidMaskedIdException(String message, Throwable cause) {
        super(message, cause);
    }
}
