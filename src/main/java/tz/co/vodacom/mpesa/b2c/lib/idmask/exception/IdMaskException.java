package tz.co.vodacom.mpesa.b2c.lib.idmask.exception;

/**
 * Base type for all errors raised by this library.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class IdMaskException extends RuntimeException {

    public IdMaskException(String message) {
        super(message);
    }

    public IdMaskException(String message, Throwable cause) {
        super(message, cause);
    }
}
