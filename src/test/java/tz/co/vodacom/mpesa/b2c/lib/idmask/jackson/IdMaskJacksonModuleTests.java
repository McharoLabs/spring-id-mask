package tz.co.vodacom.mpesa.b2c.lib.idmask.jackson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.Mask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.IdMaskException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.HashidsIdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class IdMaskJacksonModuleTests {

    private final IdMasker masker = new HashidsIdMasker("unit-test-salt", 32, null);
    private final JsonMapper mapper = JsonMapper.builder().addModule(new IdMaskJacksonModule(masker)).build();

    record Response(@Mask Long id, @Mask int count, @Mask Long missing, Long plain,
                    @Mask List<Long> ids, @Mask Optional<Long> parent, @Mask Integer[] others) { }

    @Test
    void masksAnnotatedProperties() {
        String json = mapper.writeValueAsString(new Response(42L, 7, null, 5L, List.of(1L, 2L),
                Optional.of(3L), new Integer[] {4}));

        Map<String, Object> tree = mapper.readValue(json, Map.class);
        assertThat(tree.get("id")).isEqualTo(masker.mask(42));
        assertThat(tree.get("count")).isEqualTo(masker.mask(7));
        assertThat(tree.get("missing")).isNull();
        assertThat(tree.get("plain")).isEqualTo(5);
        assertThat(tree.get("ids")).isEqualTo(List.of(masker.mask(1), masker.mask(2)));
        assertThat(tree.get("parent")).isEqualTo(masker.mask(3));
        assertThat(tree.get("others")).isEqualTo(List.of(masker.mask(4)));
    }

    /** Classic bean with the annotation on the field and Lombok-style getters/setters. */
    static class Bean {
        @Mask
        @UnMask(message = "Invalid bean id")
        private Long id;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }
    }

    @Test
    void worksOnFieldsOfBeansWithAccessors() {
        Bean bean = new Bean();
        bean.setId(10L);
        String json = mapper.writeValueAsString(bean);
        assertThat(json).isEqualTo("{\"id\":\"" + masker.mask(10) + "\"}");
        assertThat(mapper.readValue(json, Bean.class).getId()).isEqualTo(10L);

        assertThatThrownBy(() -> mapper.readValue("{\"id\":\"bad\"}", Bean.class))
                .rootCause().isInstanceOf(InvalidMaskedIdException.class).hasMessage("Invalid bean id");
    }

    record Request(@UnMask(message = "Invalid account id") Long accountId,
                   @UnMask int small,
                   @UnMask List<Long> ids,
                   @UnMask Set<Integer> tags,
                   String note) { }

    @Test
    void unmasksAnnotatedProperties() {
        String json = """
                {"accountId":"%s","small":"%s","ids":["%s","%s"],"tags":["%s"],"note":"hi"}
                """.formatted(masker.mask(42), masker.mask(7), masker.mask(1), masker.mask(2), masker.mask(9));

        Request request = mapper.readValue(json, Request.class);

        assertThat(request.accountId()).isEqualTo(42L);
        assertThat(request.small()).isEqualTo(7);
        assertThat(request.ids()).containsExactly(1L, 2L);
        assertThat(request.tags()).containsExactly(9);
        assertThat(request.note()).isEqualTo("hi");
    }

    @Test
    void keepsNullAndTreatsEmptyStringAsNull() {
        Request request = mapper.readValue("{\"accountId\":null,\"ids\":null}", Request.class);
        assertThat(request.accountId()).isNull();
        assertThat(request.ids()).isNull();
        assertThat(mapper.readValue("{\"accountId\":\"\"}", Request.class).accountId()).isNull();
    }

    @Test
    void failsWithTheAnnotationMessage() {
        assertThatThrownBy(() -> mapper.readValue("{\"accountId\":\"tampered\"}", Request.class))
                .rootCause().isInstanceOf(InvalidMaskedIdException.class).hasMessage("Invalid account id");
    }

    @Test
    void rejectsRawNumbers() {
        assertThatThrownBy(() -> mapper.readValue("{\"accountId\":42}", Request.class))
                .rootCause().isInstanceOf(InvalidMaskedIdException.class).hasMessage("Invalid account id");
    }

    @Test
    void rejectsInvalidElementsWithTheDefaultMessage() {
        String json = "{\"ids\":[\"%s\",\"nope\"]}".formatted(masker.mask(1));
        assertThatThrownBy(() -> mapper.readValue(json, Request.class))
                .rootCause().isInstanceOf(InvalidMaskedIdException.class).hasMessage("Invalid ID provided");
    }

    @Test
    void rejectsIdsTooLargeForInt() {
        String json = "{\"small\":\"%s\"}".formatted(masker.mask(Integer.MAX_VALUE + 1L));
        assertThatThrownBy(() -> mapper.readValue(json, Request.class))
                .rootCause().isInstanceOf(InvalidMaskedIdException.class);
    }

    record WithOptional(@UnMask Optional<Long> id, @UnMask Long[] ids) { }

    @Test
    void unmasksOptionalAndArrays() {
        WithOptional value = mapper.readValue("{\"id\":\"%s\",\"ids\":[\"%s\"]}".formatted(masker.mask(8), masker.mask(9)),
                WithOptional.class);
        assertThat(value.id()).contains(8L);
        assertThat(value.ids()).containsExactly(9L);
    }

    record Wrong(@Mask String id) { }

    @Test
    void rejectsUnsupportedTypes() {
        assertThatThrownBy(() -> mapper.writeValueAsString(new Wrong("x")))
                .isInstanceOf(IdMaskException.class)
                .hasMessageContaining("@Mask on 'id' is not supported");
    }
}
