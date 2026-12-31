package tz.co.vodacom.mpesa.b2c.lib.idmask.config;

import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.web.IdMaskExceptionHandler;
import tz.co.vodacom.mpesa.b2c.lib.idmask.web.IdMaskWebMvcConfigurer;
import tz.co.vodacom.mpesa.b2c.lib.idmask.web.UnMaskArgumentResolverPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC support: {@code @UnMask} on controller parameters, and the {@code 400 Bad Request}
 * response for invalid masked IDs.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@AutoConfiguration(after = IdMaskAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(WebMvcConfigurer.class)
@ConditionalOnBean(IdMasker.class)
public class IdMaskWebMvcAutoConfiguration {

    @Bean
    public IdMaskWebMvcConfigurer idMaskWebMvcConfigurer(IdMasker idMasker) {
        return new IdMaskWebMvcConfigurer(idMasker);
    }

    @Bean
    public static UnMaskArgumentResolverPostProcessor unMaskArgumentResolverPostProcessor() {
        return new UnMaskArgumentResolverPostProcessor();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBooleanProperty(name = IdMaskProperties.PREFIX + ".error-handler.enabled", matchIfMissing = true)
    public IdMaskExceptionHandler idMaskExceptionHandler() {
        return new IdMaskExceptionHandler();
    }
}
