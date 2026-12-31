package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;

/**
 * Reads a masked string into a {@code Long} or {@code Integer} ID. Used for properties annotated
 * with {@link tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask @UnMask}.
 *
 * <p>Only JSON strings are accepted: a plain number is rejected, so clients cannot bypass masking
 * by sending raw IDs. An empty string reads as {@code null} (rejected for {@code long}/{@code int}).
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class UnmaskIdDeserializer extends StdDeserializer<Number> {

    private final IdMasker masker;
    private final Class<?> targetType;
    private final String message;

    public UnmaskIdDeserializer(IdMasker masker, Class<?> targetType, String message) {
        super(Number.class);
        this.masker = masker;
        this.targetType = targetType;
        this.message = message;
    }

    @Override
    public Number deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        if (!p.hasToken(JsonToken.VALUE_STRING)) {
            throw new InvalidMaskedIdException(message);
        }
        String text = p.getString();
        if (text.isEmpty()) {
            if (targetType.isPrimitive()) {
                throw new InvalidMaskedIdException(message);
            }
            return null;
        }
        long id = masker.unmask(text, message);
        return IdTypes.toTarget(id, targetType, message);
    }

    /** A missing or {@code null} primitive reads as {@code 0}, like Jackson's own number handling. */
    @Override
    public Object getNullValue(DeserializationContext ctxt) {
        if (targetType == long.class) {
            return 0L;
        }
        if (targetType == int.class) {
            return 0;
        }
        return null;
    }
}
