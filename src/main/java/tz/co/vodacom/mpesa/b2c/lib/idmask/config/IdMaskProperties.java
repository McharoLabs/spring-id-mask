package tz.co.vodacom.mpesa.b2c.lib.idmask.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for ID masking, bound from {@code mcharolabs.id-mask.*}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@Getter
@Setter
@ConfigurationProperties(prefix = IdMaskProperties.PREFIX)
public class IdMaskProperties {

    public static final String PREFIX = "mcharolabs.id-mask";

    /**
     * Secret salt. Required. Changing it changes every masked ID, so links and stored masked IDs
     * stop working. Use the same value as the {@code salt} of nestjs-id-masking to share IDs with it.
     */
    private String salt;

    /** Minimum length of a masked ID. 32 matches nestjs-id-masking. */
    private int minLength = 32;

    /**
     * Characters used in masked IDs: at least 16 unique characters, no spaces. Empty uses the
     * Hashids default ({@code a-z}, {@code A-Z}, {@code 0-9}).
     */
    private String alphabet = "";

    private final ErrorHandler errorHandler = new ErrorHandler();

    /**
     * Fails fast on settings that would be unsafe at runtime.
     *
     * @throws IllegalStateException if a setting is invalid
     */
    public void validate() {
        if (salt == null || salt.isBlank()) {
            throw new IllegalStateException(PREFIX + ".salt must be set. Use a long random secret, "
                    + "for example from an environment variable: " + PREFIX + ".salt=${ID_MASK_SALT}");
        }
        if (minLength < 0) {
            throw new IllegalStateException(PREFIX + ".min-length must be 0 or greater, was " + minLength);
        }
    }

    @Getter
    @Setter
    public static class ErrorHandler {

        /**
         * Whether to register the default handler that turns an invalid masked ID into
         * {@code 400 Bad Request} with the {@code @UnMask(message)} as the problem detail.
         */
        private boolean enabled = true;
    }
}
