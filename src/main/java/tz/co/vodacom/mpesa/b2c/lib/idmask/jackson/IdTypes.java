package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;

/**
 * The ID types {@code @Mask} and {@code @UnMask} support, and conversion between them.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public final class IdTypes {

    private IdTypes() {
    }

    /** Whether {@code type} is {@code Long}, {@code long}, {@code Integer} or {@code int}. */
    public static boolean isSupported(Class<?> type) {
        return type == Long.class || type == long.class || type == Integer.class || type == int.class;
    }

    /** Converts an unmasked ID to {@code targetType}, rejecting values that do not fit an {@code int}. */
    public static Number toTarget(long id, Class<?> targetType, String message) {
        if (targetType == Integer.class || targetType == int.class) {
            if (id > Integer.MAX_VALUE) {
                throw new InvalidMaskedIdException(message);
            }
            return (int) id;
        }
        return id;
    }
}
