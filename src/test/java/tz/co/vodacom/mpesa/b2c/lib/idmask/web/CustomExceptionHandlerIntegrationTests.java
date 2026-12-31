package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;
import tz.co.vodacom.mpesa.b2c.lib.idmask.support.TestApplication;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** With the default handler turned off, the application's own handler receives the exception and its message. */
@SpringBootTest(classes = TestApplication.class, properties = {
        "mcharolabs.id-mask.salt=integration-test-salt",
        "mcharolabs.id-mask.error-handler.enabled=false"})
@AutoConfigureMockMvc
@Import(CustomExceptionHandlerIntegrationTests.AppErrors.class)
class CustomExceptionHandlerIntegrationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void applicationHandlerReceivesTheAnnotationMessage() throws Exception {
        mvc.perform(get("/users/{id}", "tampered"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("Invalid user id"));
        mvc.perform(get("/teams").param("teamId", "bad"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("Invalid team id"));
    }

    @TestConfiguration
    @RestControllerAdvice
    static class AppErrors {
        @ExceptionHandler(InvalidMaskedIdException.class)
        ResponseEntity<Map<String, String>> invalidId(InvalidMaskedIdException ex) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of("error", ex.getMessage()));
        }
    }
}
