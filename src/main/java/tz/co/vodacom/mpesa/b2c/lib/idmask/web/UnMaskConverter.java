package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.jackson.IdTypes;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import java.util.Set;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;

/**
 * Converts a masked string to {@code Long}/{@code Integer} for targets annotated with
 * {@link UnMask @UnMask}: {@code @PathVariable} and {@code @RequestParam} parameters, and fields of
 * {@code @ModelAttribute} objects. Targets without the annotation are left to Spring's own converters.
 *
 * <p>A failure is also recorded in {@link UnMaskFailures}, because Spring's data binder falls back
 * to its default number parsing when a converter fails, which would otherwise accept a raw ID.
 *
 * <p>An empty value converts to {@code null}, as Spring does for numbers, so an optional
 * parameter sent as {@code ?id=} is treated as absent.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class UnMaskConverter implements ConditionalGenericConverter {

    private final IdMasker masker;

    public UnMaskConverter(IdMasker masker) {
        this.masker = masker;
    }

    @Override
    public Set<ConvertiblePair> getConvertibleTypes() {
        return Set.of(new ConvertiblePair(String.class, Long.class), new ConvertiblePair(String.class, Integer.class));
    }

    @Override
    public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
        return targetType.hasAnnotation(UnMask.class);
    }

    @Override
    public Object convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
        String text = (String) source;
        if (text == null || text.isEmpty()) {
            return null;
        }
        UnMask unMask = targetType.getAnnotation(UnMask.class);
        String message = unMask != null ? unMask.message() : UnMask.DEFAULT_MESSAGE;
        try {
            return IdTypes.toTarget(masker.unmask(text.trim(), message), targetType.getType(), message);
        }
        catch (InvalidMaskedIdException ex) {
            UnMaskFailures.record(ex);
            throw ex;
        }
    }
}
