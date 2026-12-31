package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import java.util.List;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registers the {@link UnMaskConverter} and the {@link InvalidMaskedIdExceptionResolver}.
 * {@link UnMaskArgumentResolverPostProcessor} completes the setup.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class IdMaskWebMvcConfigurer implements WebMvcConfigurer {

    private final IdMasker masker;

    public IdMaskWebMvcConfigurer(IdMasker masker) {
        this.masker = masker;
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(new UnMaskConverter(masker));
    }

    @Override
    public void extendHandlerExceptionResolvers(List<HandlerExceptionResolver> resolvers) {
        resolvers.add(0, new InvalidMaskedIdExceptionResolver(resolvers));
    }
}
