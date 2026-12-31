package tz.co.vodacom.mpesa.b2c.lib.idmask.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Writes a numeric ID as a masked string when the object is serialized to JSON.
 *
 * <pre>{@code
 * public record UserResponse(@Mask Long id, String name) { }
 * // {"id":"Xk9vQ2...","name":"Ada"}
 * }</pre>
 *
 * <p>Supported types: {@code Long}, {@code long}, {@code Integer}, {@code int}, and collections,
 * arrays or {@code Optional} of {@code Long}/{@code Integer}. {@code null} stays {@code null}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface Mask {
}
