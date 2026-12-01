package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.EmailAlreadyUsedException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.HouseService;
import org.example.housematesolution.Presentation.controllers.HouseController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of HouseController. The service is mocked, so only the controller layer runs.
@WebMvcTest(HouseController.class)
class HouseControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HouseService houseService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    private final String validCreateRequest = """
            {"houseName": "Student House", "name": "Inci", "email": "inci@example.com"}
            """;

    // ---------- POST /houses ----------

    @Test
    void createHouse_validRequest_returns201WithCreatorAndJoinCode() throws Exception {
        User creator = new User(UUID.randomUUID(), "Inci", "inci@example.com", house);
        when(houseService.createHouse("Student House", "Inci", "inci@example.com")).thenReturn(creator);

        mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(validCreateRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Inci"))
                .andExpect(jsonPath("$.houseId").value(house.getId().toString()))
                .andExpect(jsonPath("$.houseName").value("Student House"))
                .andExpect(jsonPath("$.joinCode").value("ABC123"));
    }

    @Test
    void createHouse_emailAlreadyUsed_returns409() throws Exception {
        when(houseService.createHouse("Student House", "Inci", "inci@example.com"))
                .thenThrow(new EmailAlreadyUsedException("inci@example.com"));

        mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(validCreateRequest))
                .andExpect(status().isConflict());
    }

    // Equivalence partitioning: one request per kind of invalid input
    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"houseName": "", "name": "Inci", "email": "inci@example.com"}
            """,
            """
            {"houseName": "Student House", "name": " ", "email": "inci@example.com"}
            """,
            """
            {"houseName": "Student House", "name": "Inci", "email": "not-an-email"}
            """,
    })
    void createHouse_invalidRequest_returns400WithoutCallingService(String invalidRequest) throws Exception {
        mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(houseService, never()).createHouse(anyString(), anyString(), anyString());
    }

    @Test
    void createHouse_blankHouseName_returns400WithFieldMessage() throws Exception {
        String invalidRequest = """
                {"houseName": "", "name": "Inci", "email": "inci@example.com"}
                """;

        mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(content().string("houseName: must not be blank"));
    }

    // ---------- GET /houses/{houseId}/housemates ----------

    @Test
    void getHousemates_houseExists_returns200WithNames() throws Exception {
        when(houseService.getHousemates(house.getId())).thenReturn(List.of(
                new User(UUID.randomUUID(), "Inci", "inci@example.com", house),
                new User(UUID.randomUUID(), "Justin", "justin@example.com", house)));

        mockMvc.perform(get("/houses/{houseId}/housemates", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Inci"))
                .andExpect(jsonPath("$[1].name").value("Justin"));
    }

    @Test
    void getHousemates_houseExists_doesNotExposeEmailsOrJoinCode() throws Exception {
        when(houseService.getHousemates(house.getId())).thenReturn(List.of(
                new User(UUID.randomUUID(), "Inci", "inci@example.com", house)));

        mockMvc.perform(get("/houses/{houseId}/housemates", house.getId()))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].joinCode").doesNotExist());
    }

    @Test
    void getHousemates_houseDoesNotExist_returns404() throws Exception {
        when(houseService.getHousemates(house.getId())).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/housemates", house.getId()))
                .andExpect(status().isNotFound());
    }
}
