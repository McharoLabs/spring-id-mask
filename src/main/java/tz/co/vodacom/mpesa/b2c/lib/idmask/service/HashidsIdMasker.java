package tz.co.vodacom.mpesa.b2c.lib.idmask.service;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.IdMaskException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import org.hashids.Hashids;

/**
 * {@link IdMasker} backed by <a href="https://hashids.org">Hashids</a>.
 *
 * <p>With the same salt, minimum length and alphabet it produces exactly the same strings as the
 * {@code hashids} npm package, so IDs masked by a NestJS service using {@code nestjs-id-masking}
 * can be unmasked here and the other way round.
 *
 * <p>Thread-safe.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class HashidsIdMasker implements IdMasker {

    private final Hashids hashids;

    public HashidsIdMasker(String salt, int minLength, String alphabet) {
        if (salt == null || salt.isBlank()) {
            throw new IllegalArgumentException("salt must not be blank");
        }
        if (minLength < 0) {
            throw new IllegalArgumentException("minLength must be 0 or greater, was " + minLength);
        }
        this.hashids = (alphabet == null || alphabet.isEmpty())
                ? new Hashids(salt, minLength)
                : new Hashids(salt, minLength, alphabet);
    }

    @Override
    public String mask(long id) {
        if (id < 0 || id > MAX_ID) {
            throw new IdMaskException("Invalid ID provided: IDs must be between 0 and " + MAX_ID);
        }
        return hashids.encode(id);
    }

    @Override
    public long unmask(String maskedId, String message) {
        if (maskedId == null || maskedId.isBlank()) {
            throw new InvalidMaskedIdException(message);
        }
        long[] decoded;
        try {
            decoded = hashids.decode(maskedId);
        } catch (RuntimeException ex) {
            throw new InvalidMaskedIdException(message, ex);
        }
        if (decoded.length != 1 || decoded[0] < 0 || decoded[0] > MAX_ID) {
            throw new InvalidMaskedIdException(message);
        }
        // Only the canonical string is accepted, so one ID never has two valid masked forms.
        if (!hashids.encode(decoded[0]).equals(maskedId)) {
            throw new InvalidMaskedIdException(message);
        }
        return decoded[0];
    }
}
