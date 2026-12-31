package tz.co.vodacom.mpesa.b2c.lib.idmask.service;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.IdMaskException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;

/**
 * Converts numeric IDs to opaque strings and back.
 *
 * <p>Inject it wherever you need to mask or unmask outside of {@code @Mask} / {@code @UnMask}.
 * Define your own bean of this type to replace the default {@link HashidsIdMasker}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public interface IdMasker {

    /**
     * Masks an ID.
     *
     * @throws IdMaskException if {@code id} is negative or larger than {@link #MAX_ID}
     */
    String mask(long id);

    /**
     * Unmasks a value produced by {@link #mask(long)}.
     *
     * @throws InvalidMaskedIdException with the message {@value UnMask#DEFAULT_MESSAGE} if the value is invalid
     */
    default long unmask(String maskedId) {
        return unmask(maskedId, UnMask.DEFAULT_MESSAGE);
    }

    /**
     * Unmasks a value produced by {@link #mask(long)}.
     *
     * @param message the message of the exception thrown when the value is invalid
     * @throws InvalidMaskedIdException with {@code message} if the value is null, blank or invalid
     */
    long unmask(String maskedId, String message);

    /** Like {@link #mask(long)}, but returns {@code null} for {@code null}. */
    default String maskNullable(Long id) {
        return id == null ? null : mask(id);
    }

    /** Like {@link #unmask(String)}, but returns {@code null} for {@code null}. */
    default Long unmaskNullable(String maskedId) {
        return maskedId == null ? null : unmask(maskedId);
    }

    /** Largest ID that can be masked (2<sup>53</sup> - 1, the same limit as JavaScript's safe integers). */
    long MAX_ID = 9_007_199_254_740_991L;
}
