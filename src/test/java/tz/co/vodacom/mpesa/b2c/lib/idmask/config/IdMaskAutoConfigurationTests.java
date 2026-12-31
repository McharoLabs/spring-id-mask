package tz.co.vodacom.mpesa.b2c.lib.idmask.config;

import static org.assertj.core.api.Assertions.assertThat;

import tz.co.vodacom.mpesa.b2c.lib.idmask.jackson.IdMaskJacksonModule;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.HashidsIdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.web.IdMaskExceptionHandler;
import tz.co.vodacom.mpesa.b2c.lib.idmask.web.IdMaskWebMvcConfigurer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class IdMaskAutoConfigurationTests {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(IdMaskAutoConfiguration.class, IdMaskWebMvcAutoConfiguration.class));

    private final WebApplicationContextRunner webRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(IdMaskAutoConfiguration.class, IdMaskWebMvcAutoConfiguration.class))
            .withPropertyValues("mcharolabs.id-mask.salt=test-salt");

    @Test
    void failsWithoutSalt() {
        runner.run(context -> assertThat(context).hasFailed()
                .getFailure().rootCause().hasMessageContaining("mcharolabs.id-mask.salt must be set"));
    }

    @Test
    void registersMaskerAndJacksonModule() {
        runner.withPropertyValues("mcharolabs.id-mask.salt=test-salt", "mcharolabs.id-mask.min-length=8")
                .run(context -> {
                    assertThat(context).hasSingleBean(HashidsIdMasker.class).hasSingleBean(IdMaskJacksonModule.class);
                    assertThat(context.getBean(IdMasker.class).mask(1)).hasSizeGreaterThanOrEqualTo(8);
                    assertThat(context).doesNotHaveBean(IdMaskWebMvcConfigurer.class);
                });
    }

    @Test
    void backsOffForCustomMasker() {
        runner.withUserConfiguration(CustomMasker.class).run(context -> {
            assertThat(context).hasSingleBean(IdMasker.class).doesNotHaveBean(HashidsIdMasker.class);
            assertThat(context.getBean(IdMasker.class).mask(5)).isEqualTo("id-5");
        });
    }

    @Test
    void registersWebSupportInServletApps() {
        webRunner.run(context -> assertThat(context)
                .hasSingleBean(IdMaskWebMvcConfigurer.class)
                .hasSingleBean(IdMaskExceptionHandler.class));
    }

    @Test
    void errorHandlerCanBeTurnedOff() {
        webRunner.withPropertyValues("mcharolabs.id-mask.error-handler.enabled=false")
                .run(context -> assertThat(context)
                        .hasSingleBean(IdMaskWebMvcConfigurer.class)
                        .doesNotHaveBean(IdMaskExceptionHandler.class));
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomMasker {
        @Bean
        IdMasker idMasker() {
            return new IdMasker() {
                @Override
                public String mask(long id) {
                    return "id-" + id;
                }

                @Override
                public long unmask(String maskedId, String message) {
                    return Long.parseLong(maskedId.substring(3));
                }
            };
        }
    }
}
