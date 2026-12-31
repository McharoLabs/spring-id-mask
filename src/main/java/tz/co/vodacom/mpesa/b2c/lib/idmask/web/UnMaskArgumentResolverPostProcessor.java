package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

/**
 * Puts {@link UnMaskArgumentResolver} in front of Spring MVC's built-in argument resolvers.
 * Resolvers added through {@code WebMvcConfigurer.addArgumentResolvers} run after the built-in
 * ones, which would claim {@code @PathVariable} and {@code @RequestParam} parameters first.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class UnMaskArgumentResolverPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof RequestMappingHandlerAdapter adapter) {
            List<HandlerMethodArgumentResolver> current = adapter.getArgumentResolvers();
            if (current != null && current.stream().noneMatch(UnMaskArgumentResolver.class::isInstance)) {
                List<HandlerMethodArgumentResolver> resolvers = new ArrayList<>(current.size() + 1);
                resolvers.add(new UnMaskArgumentResolver(current));
                resolvers.addAll(current);
                adapter.setArgumentResolvers(resolvers);
            }
        }
        return bean;
    }
}
