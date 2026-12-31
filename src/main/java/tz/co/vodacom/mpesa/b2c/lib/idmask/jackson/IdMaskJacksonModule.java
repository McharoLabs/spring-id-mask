package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tools.jackson.core.Version;
import tools.jackson.databind.module.SimpleModule;

/**
 * Jackson module that makes {@link tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.Mask @Mask} and
 * {@link tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask @UnMask} work.
 *
 * <p>In a Spring Boot application it is registered for you. With a mapper you build yourself:
 * <pre>{@code
 * JsonMapper mapper = JsonMapper.builder().addModule(new IdMaskJacksonModule(idMasker)).build();
 * }</pre>
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
public class IdMaskJacksonModule extends SimpleModule {

    private static final long serialVersionUID = 1L;

    static final Version VERSION = new Version(0, 1, 0, null, "com.mcharolabs", "spring-id-mask");

    private final transient IdMasker masker;

    public IdMaskJacksonModule(IdMasker masker) {
        super("IdMaskJacksonModule", VERSION);
        this.masker = masker;
    }

    @Override
    public void setupModule(SetupContext context) {
        super.setupModule(context);
        context.insertAnnotationIntrospector(new IdMaskAnnotationIntrospector(masker));
    }
}
