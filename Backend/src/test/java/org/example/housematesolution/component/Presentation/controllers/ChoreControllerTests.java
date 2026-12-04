package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.ChoreAlreadyExistsException;
import org.example.housematesolution.Business.exceptions.ChoreNotFoundException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.controllers.ChoreController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of ChoreController: status codes, JSON and request validation.
// The service is mocked, so only the controller layer runs.
@WebMvcTest(ChoreController.class)
class ChoreControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChoreService choreService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    private ResultActions postChore(String name, int intervalDays, int effort) throws Exception {
        String body = """
                {"name": "%s", "intervalDays": %d, "effort": %d}
                """.formatted(name, intervalDays, effort);
        return mockMvc.perform(post("/houses/{houseId}/chores", house.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // ---------- POST /houses/{houseId}/chores ----------

    @Test
    void createChore_validRequest_returns201WithChore() throws Exception {
        Chore chore = new Chore(UUID.randomUUID(), "dishes", 1, 2, LocalDateTime.now(), house);
        when(choreService.createChore("Dishes", 1, 2, house.getId())).thenReturn(chore);

        postChore("Dishes", 1, 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(chore.getId().toString()))
                .andExpect(jsonPath("$.name").value("dishes"))
                .andExpect(jsonPath("$.intervalDays").value(1))
                .andExpect(jsonPath("$.effort").value(2))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createChore_validRequest_doesNotExposeHouseOrJoinCode() throws Exception {
        Chore chore = new Chore(UUID.randomUUID(), "dishes", 1, 2, LocalDateTime.now(), house);
        when(choreService.createChore("Dishes", 1, 2, house.getId())).thenReturn(chore);

        postChore("Dishes", 1, 2)
                .andExpect(jsonPath("$.house").doesNotExist())
                .andExpect(jsonPath("$.joinCode").doesNotExist());
    }

    @Test
    void createChore_choreAlreadyExists_returns409WithMessage() throws Exception {
        when(choreService.createChore("Dishes", 1, 2, house.getId()))
                .thenThrow(new ChoreAlreadyExistsException("dishes"));

        postChore("Dishes", 1, 2)
                .andExpect(status().isConflict())
                .andExpect(content().string("Chore already exists: dishes"));
    }

    @Test
    void createChore_houseDoesNotExist_returns404() throws Exception {
        when(choreService.createChore("Dishes", 1, 2, house.getId()))
                .thenThrow(new HouseNotFoundException(house.getId()));

        postChore("Dishes", 1, 2)
                .andExpect(status().isNotFound());
    }

    // Boundary values: both sides of each @Min/@Max limit in CreateChoreRequest
    @ParameterizedTest(name = "intervalDays={0}, effort={1} -> {2}")
    @CsvSource({
            "0, 2, 400",
            "1, 2, 201",
            "7, 2, 201",
            "8, 2, 400",
            "1, 0, 400",
            "1, 1, 201",
            "1, 3, 201",
            "1, 4, 400",
    })
    void createChore_numberOnBoundary_returnsExpectedStatus(int intervalDays, int effort, int expectedStatus)
            throws Exception {
        when(choreService.createChore(anyString(), anyInt(), anyInt(), any(UUID.class)))
                .thenReturn(new Chore(UUID.randomUUID(), "dishes", intervalDays, effort, LocalDateTime.now(), house));

        postChore("Dishes", intervalDays, effort)
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void createChore_nameOf50Characters_returns201() throws Exception {
        String name = "a".repeat(50);
        when(choreService.createChore(anyString(), anyInt(), anyInt(), any(UUID.class)))
                .thenReturn(new Chore(UUID.randomUUID(), name, 1, 2, LocalDateTime.now(), house));

        postChore(name, 1, 2)
                .andExpect(status().isCreated());
    }

    @Test
    void createChore_nameOf51Characters_returns400() throws Exception {
        postChore("a".repeat(51), 1, 2)
                .andExpect(status().isBadRequest());
    }

    @Test
    void createChore_blankName_returns400WithoutCallingService() throws Exception {
        postChore("", 1, 2)
                .andExpect(status().isBadRequest())
                .andExpect(content().string("name: must not be blank"));

        verify(choreService, never()).createChore(anyString(), anyInt(), anyInt(), any(UUID.class));
    }

    // ---------- GET /houses/{houseId}/chores ----------

    @Test
    void getChores_houseExists_returns200WithChores() throws Exception {
        when(choreService.getChores(house.getId())).thenReturn(List.of(
                new Chore(UUID.randomUUID(), "dishes", 1, 2, LocalDateTime.now(), house),
                new Chore(UUID.randomUUID(), "vacuum", 7, 3, LocalDateTime.now(), house)));

        mockMvc.perform(get("/houses/{houseId}/chores", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("dishes"))
                .andExpect(jsonPath("$[1].name").value("vacuum"));
    }

    @Test
    void getChores_houseDoesNotExist_returns404() throws Exception {
        when(choreService.getChores(house.getId())).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/chores", house.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getChores_houseIdIsNotUuid_returns400() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    // ---------- GET /houses/{houseId}/chores/{choreId}/assignee ----------

    @Test
    void getAssignee_choreExists_returns200WithIdAndName() throws Exception {
        UUID choreId = UUID.randomUUID();
        User anna = new User(UUID.randomUUID(), "Anna", "anna@example.com", house, LocalDateTime.now(), null);
        when(choreService.assignChore(house.getId(), choreId)).thenReturn(anna);

        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", house.getId(), choreId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(anna.getId().toString()))
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void getAssignee_choreNotFound_returns404() throws Exception {
        UUID choreId = UUID.randomUUID();
        when(choreService.assignChore(house.getId(), choreId)).thenThrow(new ChoreNotFoundException(choreId));

        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", house.getId(), choreId))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAssignee_choreIdIsNotUuid_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", house.getId(), "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(choreService, never()).assignChore(any(), any());
    }

    @Test
    void getAssignee_houseIdIsNotUuid_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", "not-a-uuid", UUID.randomUUID()))
                .andExpect(status().isBadRequest());

        verify(choreService, never()).assignChore(any(), any());
    }
}
