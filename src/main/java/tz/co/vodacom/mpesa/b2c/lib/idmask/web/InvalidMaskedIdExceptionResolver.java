package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

/**
 * Spring wraps errors from argument conversion and JSON reading in its own exceptions
 * ({@code MethodArgumentTypeMismatchException}, {@code HttpMessageNotReadableException},
 * {@code BindException}). This resolver finds an {@link InvalidMaskedIdException} inside them and
 * resolves that instead, so {@code @ExceptionHandler(InvalidMaskedIdException.class)} methods, and
 * the default {@link IdMaskExceptionHandler}, receive it with its {@code @UnMask(message)}.
 *
 * <p>Any other exception is left untouched.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class InvalidMaskedIdExceptionResolver implements HandlerExceptionResolver, Ordered {

    private final List<HandlerExceptionResolver> delegates;

    public InvalidMaskedIdExceptionResolver(List<HandlerExceptionResolver> delegates) {
        this.delegates = List.copyOf(delegates);
    }

    @Override
    public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response,
                                         Object handler, Exception ex) {
        if (ex instanceof InvalidMaskedIdException) {
            return null;
        }
        InvalidMaskedIdException cause = find(ex);
        if (cause == null) {
            return null;
        }
        for (HandlerExceptionResolver delegate : delegates) {
            ModelAndView result = delegate.resolveException(request, response, handler, cause);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    static InvalidMaskedIdException find(Throwable ex) {
        Map<Throwable, Boolean> seen = new IdentityHashMap<>();
        for (Throwable t = ex; t != null && seen.put(t, Boolean.TRUE) == null; t = t.getCause()) {
            if (t instanceof InvalidMaskedIdException found) {
                return found;
            }
            if (t instanceof BindingResult result) {
                InvalidMaskedIdException found = find(result);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static InvalidMaskedIdException find(BindingResult result) {
        for (ObjectError error : result.getAllErrors()) {
            if (error.contains(Throwable.class)) {
                InvalidMaskedIdException found = find(error.unwrap(Throwable.class));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
