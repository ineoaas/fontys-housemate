package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.EmailAlreadyUsedException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.HouseService;
import org.example.housematesolution.Presentation.controllers.UserController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of UserController. The service is mocked, so only the controller layer runs.
@WebMvcTest(UserController.class)
class UserControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HouseService houseService;

    private final String validJoinRequest = """
            {"joinCode": "ABC123", "name": "Justin", "email": "justin@example.com"}
            """;

    // ---------- POST /users (join a house) ----------

    @Test
    void joinHouse_validRequest_returns201WithUserAndHouse() throws Exception {
        House house = new House(UUID.randomUUID(), "Student House", "ABC123");
        User user = new User(UUID.randomUUID(), "Justin", "justin@example.com", house);
        when(houseService.joinHouse("ABC123", "Justin", "justin@example.com")).thenReturn(user);

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(validJoinRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.name").value("Justin"))
                .andExpect(jsonPath("$.houseId").value(house.getId().toString()))
                .andExpect(jsonPath("$.houseName").value("Student House"))
                .andExpect(jsonPath("$.joinCode").value("ABC123"));
    }

    @Test
    void joinHouse_unknownJoinCode_returns404() throws Exception {
        when(houseService.joinHouse("ABC123", "Justin", "justin@example.com"))
                .thenThrow(new HouseNotFoundException("ABC123"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(validJoinRequest))
                .andExpect(status().isNotFound());
    }

    @Test
    void joinHouse_emailAlreadyUsed_returns409() throws Exception {
        when(houseService.joinHouse("ABC123", "Justin", "justin@example.com"))
                .thenThrow(new EmailAlreadyUsedException("justin@example.com"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(validJoinRequest))
                .andExpect(status().isConflict());
    }

    // Equivalence partitioning: one request per kind of invalid input
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"joinCode": "", "name": "Justin", "email": "justin@example.com"}
            """,
            """
            {"joinCode": "ABC123", "name": "", "email": "justin@example.com"}
            """,
            """
            {"joinCode": "ABC123", "name": "Justin", "email": "not-an-email"}
            """,
    })
    void joinHouse_invalidRequest_returns400WithoutCallingService(String invalidRequest) throws Exception {
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(houseService, never()).joinHouse(anyString(), anyString(), anyString());
    }
}
