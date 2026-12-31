package tz.co.vodacom.mpesa.b2c.lib.idmask.config;

import tz.co.vodacom.mpesa.b2c.lib.idmask.jackson.IdMaskJacksonModule;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.HashidsIdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Registers the {@link IdMasker} and the Jackson module behind {@code @Mask} and {@code @UnMask}.
 * Spring Boot adds every {@code JacksonModule} bean to the application's {@code JsonMapper}.
 *
 * <p>Define your own {@link IdMasker} bean to replace the default {@link HashidsIdMasker}.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
@AutoConfiguration(beforeName = "org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration")
@EnableConfigurationProperties(IdMaskProperties.class)
public class IdMaskAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(IdMasker.class)
    public HashidsIdMasker idMasker(IdMaskProperties properties) {
        properties.validate();
        return new HashidsIdMasker(properties.getSalt(), properties.getMinLength(), properties.getAlphabet());
    }

    @Bean
    @ConditionalOnMissingBean
    public IdMaskJacksonModule idMaskJacksonModule(IdMasker idMasker) {
        return new IdMaskJacksonModule(idMasker);
    }
}
