package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tz.co.vodacom.mpesa.b2c.lib.idmask.service.IdMasker;
import tz.co.vodacom.mpesa.b2c.lib.idmask.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = TestApplication.class, properties = "mcharolabs.id-mask.salt=integration-test-salt")
@AutoConfigureMockMvc
class IdMaskWebMvcIntegrationTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    IdMasker masker;

    @Test
    void unmasksPathVariableAndMasksResponse() throws Exception {
        mvc.perform(get("/users/{id}", masker.mask(42)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(masker.mask(42)))
                .andExpect(jsonPath("$.managerId").value(masker.mask(43)))
                .andExpect(jsonPath("$.name").value("user-42"));
    }

    @Test
    void invalidPathVariableReturnsTheAnnotationMessage() throws Exception {
        mvc.perform(get("/users/{id}", "tampered"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Invalid user id"));
    }

    @Test
    void rawNumericPathVariableIsRejected() throws Exception {
        mvc.perform(get("/users/{id}", "42"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid user id"));
    }

    @Test
    void intParameterUsesDefaultMessage() throws Exception {
        mvc.perform(get("/users/{id}/int", masker.mask(7))).andExpect(status().isOk()).andExpect(content().string("7"));
        mvc.perform(get("/users/{id}/int", "nope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid ID provided"));
    }

    @Test
    void parametersWithoutUnMaskAreUntouched() throws Exception {
        mvc.perform(get("/users/plain/{id}", "42")).andExpect(status().isOk()).andExpect(content().string("42"));
    }

    @Test
    void unmasksRequestParameters() throws Exception {
        mvc.perform(get("/users").param("managerId", masker.mask(5)))
                .andExpect(status().isOk())
                .andExpect(content().json("[5]"));
        mvc.perform(get("/users").param("ids", masker.mask(1), masker.mask(2)))
                .andExpect(status().isOk())
                .andExpect(content().json("[1,2]"));
        mvc.perform(get("/users").param("ids", masker.mask(1) + "," + masker.mask(3)))
                .andExpect(status().isOk())
                .andExpect(content().json("[1,3]"));
    }

    @Test
    void emptyOptionalRequestParameterIsAbsent() throws Exception {
        mvc.perform(get("/users").param("managerId", "")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void invalidRequestParametersReturnTheAnnotationMessage() throws Exception {
        mvc.perform(get("/users").param("managerId", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid manager id"));
        mvc.perform(get("/users").param("ids", masker.mask(1), "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid ids"));
    }

    @Test
    void unmasksModelAttributeFields() throws Exception {
        mvc.perform(get("/teams").param("teamId", masker.mask(9)))
                .andExpect(status().isOk())
                .andExpect(content().string("9"));
        mvc.perform(get("/teams").param("teamId", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid team id"));
    }

    @Test
    void unmasksOptionalAndArrayParameters() throws Exception {
        mvc.perform(get("/optional").param("id", masker.mask(3)).param("more", masker.mask(4), masker.mask(5)))
                .andExpect(status().isOk())
                .andExpect(content().string("3|[4, 5]"));
        mvc.perform(get("/optional")).andExpect(status().isOk()).andExpect(content().string("none|"));
        mvc.perform(get("/optional").param("id", "3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid ID provided"));
    }

    @Test
    void unmasksJavaBeanQueryObjects() throws Exception {
        mvc.perform(get("/projects").param("ownerId", masker.mask(4)).param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().json("[4,2]"));
        mvc.perform(get("/projects").param("ownerId", "bad").param("page", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid owner id"));
    }

    /** Spring falls back to plain number parsing when a converter fails; raw IDs must still be refused. */
    @Test
    void rawNumericIdsAreRejectedEverywhere() throws Exception {
        mvc.perform(get("/users").param("managerId", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid manager id"));
        mvc.perform(get("/users").param("ids", "1", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid ids"));
        mvc.perform(get("/teams").param("teamId", "9"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid team id"));
        mvc.perform(get("/projects").param("ownerId", "4"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid owner id"));
        mvc.perform(post("/transfers").contentType(MediaType.APPLICATION_JSON).content("{\"accountId\":77}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid account id"));
    }

    @Test
    void unmasksRequestBodyAndMasksResponse() throws Exception {
        mvc.perform(post("/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"%s\",\"amount\":100}".formatted(masker.mask(77))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(masker.mask(77)))
                .andExpect(jsonPath("$.amount").value(100));
    }

    @Test
    void invalidRequestBodyReturnsTheAnnotationMessage() throws Exception {
        mvc.perform(post("/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"bad\",\"amount\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid account id"));
    }

    @Test
    void otherErrorsAreLeftToSpring() throws Exception {
        mvc.perform(post("/transfers").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Invalid account id"))));
    }
}
