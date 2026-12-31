package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.Mask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.IdMaskException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tools.jackson.core.Version;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.cfg.MapperConfig;
import tools.jackson.databind.introspect.Annotated;
import tools.jackson.databind.introspect.AnnotatedMethod;
import tools.jackson.databind.introspect.NopAnnotationIntrospector;

/**
 * Finds {@link Mask @Mask} and {@link UnMask @UnMask} on properties and returns the matching
 * serializer or deserializer. For a collection, array or {@code Optional} the masking is applied
 * to each element.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class IdMaskAnnotationIntrospector extends NopAnnotationIntrospector {

    private static final long serialVersionUID = 1L;

    private final transient IdMasker masker;

    public IdMaskAnnotationIntrospector(IdMasker masker) {
        this.masker = masker;
    }

    @Override
    public Version version() {
        return IdMaskJacksonModule.VERSION;
    }

    @Override
    public Object findSerializer(MapperConfig<?> config, Annotated a) {
        if (a.hasAnnotation(Mask.class)) {
            JavaType type = valueType(a);
            if (type != null && IdTypes.isSupported(type.getRawClass())) {
                return new MaskIdSerializer(masker);
            }
            elementType(type, a, Mask.class); // fails fast on unsupported types
        }
        return null;
    }

    @Override
    public Object findContentSerializer(MapperConfig<?> config, Annotated a) {
        if (a.hasAnnotation(Mask.class) && elementType(valueType(a), a, Mask.class) != null) {
            return new MaskIdSerializer(masker);
        }
        return null;
    }

    @Override
    public Object findDeserializer(MapperConfig<?> config, Annotated a) {
        UnMask unMask = a.getAnnotation(UnMask.class);
        if (unMask != null) {
            JavaType type = valueType(a);
            if (type != null && IdTypes.isSupported(type.getRawClass())) {
                return new UnmaskIdDeserializer(masker, type.getRawClass(), unMask.message());
            }
            elementType(type, a, UnMask.class); // fails fast on unsupported types
        }
        return null;
    }

    @Override
    public Object findContentDeserializer(MapperConfig<?> config, Annotated a) {
        UnMask unMask = a.getAnnotation(UnMask.class);
        if (unMask != null) {
            JavaType element = elementType(valueType(a), a, UnMask.class);
            if (element != null) {
                return new UnmaskIdDeserializer(masker, element.getRawClass(), unMask.message());
            }
        }
        return null;
    }

    /**
     * The type of the property's value: for a getter its return type, for a setter its parameter
     * type, and for a field, constructor parameter or record component its declared type.
     */
    private static JavaType valueType(Annotated a) {
        if (a instanceof AnnotatedMethod method) {
            if (method.getParameterCount() == 1) {
                return method.getParameterType(0);
            }
            return method.getParameterCount() == 0 ? method.getType() : null;
        }
        return a.getType();
    }

    /**
     * Returns the element type when {@code type} is a container of supported IDs, {@code null} when
     * it is a supported ID itself, and fails for anything else so a misplaced annotation is noticed.
     */
    private static JavaType elementType(JavaType type, Annotated a, Class<?> annotation) {
        if (type == null) {
            return null;
        }
        if (IdTypes.isSupported(type.getRawClass())) {
            return null;
        }
        JavaType content = type.getContentType();
        if ((type.isContainerType() || type.isReferenceType()) && !type.isMapLikeType()
                && content != null && !content.isPrimitive() && IdTypes.isSupported(content.getRawClass())) {
            return content;
        }
        throw new IdMaskException("@" + annotation.getSimpleName() + " on '" + a.getName()
                + "' is not supported for type " + type.toCanonical()
                + ": use Long, long, Integer, int, or a collection, Long[]/Integer[] array or Optional of Long/Integer");
    }
}
