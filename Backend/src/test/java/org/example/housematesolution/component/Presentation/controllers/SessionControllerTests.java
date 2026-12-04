package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.InvalidLoginException;
import org.example.housematesolution.Business.services.HouseService;
import org.example.housematesolution.Presentation.controllers.SessionController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of SessionController (logging back in). The service is mocked, so only the controller layer runs.
@WebMvcTest(SessionController.class)
class SessionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HouseService houseService;

    // ---------- POST /sessions (log back in) ----------

    private static String loginBody(String email, String joinCode) {
        return """
                {"email": "%s", "joinCode": "%s"}
                """.formatted(email, joinCode);
    }

    @Test
    void createSession_validCredentials_returns201WithUserAndHouse() throws Exception {
        House house = new House(UUID.randomUUID(), "Student House", "ABC123");
        User user = new User(UUID.randomUUID(), "Inci", "inci@example.com", house);
        when(houseService.login("inci@example.com", "ABC123")).thenReturn(user);

        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(loginBody("inci@example.com", "ABC123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.name").value("Inci"))
                .andExpect(jsonPath("$.houseId").value(house.getId().toString()))
                .andExpect(jsonPath("$.houseName").value("Student House"))
                .andExpect(jsonPath("$.joinCode").value("ABC123"));
    }

    @Test
    void createSession_validCredentials_doesNotExposeEmail() throws Exception {
        House house = new House(UUID.randomUUID(), "Student House", "ABC123");
        when(houseService.login("inci@example.com", "ABC123"))
                .thenReturn(new User(UUID.randomUUID(), "Inci", "inci@example.com", house));

        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(loginBody("inci@example.com", "ABC123")))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void createSession_invalidLogin_returns401WithMessage() throws Exception {
        when(houseService.login("inci@example.com", "XYZ789")).thenThrow(new InvalidLoginException());

        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(loginBody("inci@example.com", "XYZ789")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("No housemate found with that email and join code."));
    }

    // Equivalence partitioning: one request per kind of invalid input
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"email": "", "joinCode": "ABC123"}
            """,
            """
            {"email": "not-an-email", "joinCode": "ABC123"}
            """,
            """
            {"email": "inci@example.com", "joinCode": ""}
            """,
            """
            {"email": "inci@example.com", "joinCode": "   "}
            """,
            """
            {"joinCode": "ABC123"}
            """,
    })
    void createSession_invalidRequest_returns400WithoutCallingService(String invalidRequest) throws Exception {
        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(houseService, never()).login(anyString(), anyString());
    }

    // Boundary values on both sides of the limits in CreateSessionRequest: joinCode max 20, email max 100
    @ParameterizedTest(name = "joinCode length {0} -> {1}")
    @CsvSource({"20, 201", "21, 400"})
    void createSession_joinCodeLengthOnBoundary_returnsExpectedStatus(int length, int expectedStatus) throws Exception {
        when(houseService.login(anyString(), anyString()))
                .thenReturn(new User(UUID.randomUUID(), "Inci", "inci@example.com", new House(UUID.randomUUID(), "Student House", "ABC123")));

        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(loginBody("inci@example.com", "A".repeat(length))))
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest(name = "email length {0} -> {1}")
    @CsvSource({"100, 201", "101, 400"})
    void createSession_emailLengthOnBoundary_returnsExpectedStatus(int length, int expectedStatus) throws Exception {
        // @Email also limits the part before @ to 64 characters, so the extra length goes into the domain
        String local = "a".repeat(50);
        String email = local + "@" + "b".repeat(length - local.length() - "@.com".length()) + ".com";
        when(houseService.login(anyString(), anyString()))
                .thenReturn(new User(UUID.randomUUID(), "Inci", email, new House(UUID.randomUUID(), "Student House", "ABC123")));

        mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content(loginBody(email, "ABC123")))
                .andExpect(status().is(expectedStatus));
    }
}
