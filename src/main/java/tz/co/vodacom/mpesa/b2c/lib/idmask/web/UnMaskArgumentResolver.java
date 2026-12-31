package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.BeanUtils;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Runs before Spring's own argument resolvers for parameters that use {@link UnMask @UnMask},
 * either on the parameter itself ({@code @PathVariable}, {@code @RequestParam}, ...) or on a field of
 * a {@code @ModelAttribute} object. It delegates to the resolver Spring would have used, and if
 * unmasking failed along the way it throws the {@link InvalidMaskedIdException}, so the request is
 * rejected with the {@code @UnMask(message)} even when Spring's fallback parsing would have accepted
 * a raw ID. See {@link UnMaskFailures}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class UnMaskArgumentResolver implements HandlerMethodArgumentResolver {

    private final List<HandlerMethodArgumentResolver> delegates;
    private final Map<MethodParameter, HandlerMethodArgumentResolver> delegateCache = new ConcurrentHashMap<>();
    private final Map<Class<?>, Boolean> typeCache = new ConcurrentHashMap<>();

    public UnMaskArgumentResolver(List<HandlerMethodArgumentResolver> delegates) {
        this.delegates = List.copyOf(delegates);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        if (!usesUnMask(parameter)) {
            return false;
        }
        return delegateFor(parameter) != null;
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) throws Exception {
        HandlerMethodArgumentResolver delegate = delegateFor(parameter);
        if (delegate == null) {
            throw new IllegalStateException("No argument resolver for " + parameter);
        }
        Object result;
        try (UnMaskFailures.Capture capture = UnMaskFailures.open()) {
            try {
                result = delegate.resolveArgument(parameter, mavContainer, webRequest, binderFactory);
            }
            catch (Exception ex) {
                if (capture.failure() != null) {
                    throw capture.failure();
                }
                throw ex;
            }
            if (capture.failure() != null) {
                throw capture.failure();
            }
        }
        return result;
    }

    private HandlerMethodArgumentResolver delegateFor(MethodParameter parameter) {
        HandlerMethodArgumentResolver cached = delegateCache.get(parameter);
        if (cached != null) {
            return cached;
        }
        for (HandlerMethodArgumentResolver delegate : delegates) {
            if (delegate.supportsParameter(parameter)) {
                delegateCache.put(parameter, delegate);
                return delegate;
            }
        }
        return null;
    }

    private boolean usesUnMask(MethodParameter parameter) {
        if (parameter.hasParameterAnnotation(UnMask.class)) {
            return true;
        }
        Class<?> type = parameter.nestedIfOptional().getNestedParameterType();
        return typeCache.computeIfAbsent(type, UnMaskArgumentResolver::declaresUnMaskFields);
    }

    /** Whether a model attribute type (or one of its superclasses) has an {@code @UnMask} field or record component. */
    private static boolean declaresUnMaskFields(Class<?> type) {
        if (BeanUtils.isSimpleProperty(type) || type.getName().startsWith("java.")) {
            return false;
        }
        if (type.isRecord()) {
            for (RecordComponent component : type.getRecordComponents()) {
                if (component.isAnnotationPresent(UnMask.class)) {
                    return true;
                }
            }
        }
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (field.isAnnotationPresent(UnMask.class)) {
                    return true;
                }
            }
        }
        return false;
    }
}
