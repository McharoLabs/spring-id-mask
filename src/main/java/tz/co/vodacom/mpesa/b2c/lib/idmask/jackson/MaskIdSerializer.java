package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * Writes a {@link Number} ID as its masked string. Used for properties annotated with
 * {@link tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.Mask @Mask}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class MaskIdSerializer extends StdSerializer<Number> {

    private final IdMasker masker;

    public MaskIdSerializer(IdMasker masker) {
        super(Number.class);
        this.masker = masker;
    }

    @Override
    public void serialize(Number value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
        gen.writeString(masker.mask(value.longValue()));
    }
}
