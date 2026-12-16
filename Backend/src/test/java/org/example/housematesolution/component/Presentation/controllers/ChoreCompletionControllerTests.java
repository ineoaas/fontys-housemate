package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.controllers.ChoreCompletionController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of ChoreCompletionController. The service is mocked, so only the controller layer runs.
@WebMvcTest(ChoreCompletionController.class)
class ChoreCompletionControllerTests {

    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 11, 2, 9, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChoreService choreService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User tom = new User(UUID.randomUUID(), "Tom", "tom@example.com", house);
    private final User lisa = new User(UUID.randomUUID(), "Lisa", "lisa@example.com", house);
    private final Chore dishes = new Chore(UUID.randomUUID(), "dishes", 1, 1, MONDAY, house);

    @Test
    void getChoreHistory_houseHasCompletions_returns200WithEntries() throws Exception {
        ChoreCompletion covered = new ChoreCompletion(UUID.randomUUID(), MONDAY, dishes, house, tom, lisa);
        when(choreService.getChoreHistory(house.getId(), null, null)).thenReturn(List.of(covered));

        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(covered.getId().toString()))
                .andExpect(jsonPath("$[0].choreId").value(dishes.getId().toString()))
                .andExpect(jsonPath("$[0].choreName").value("dishes"))
                .andExpect(jsonPath("$[0].completedAt").value("2026-11-02T09:00:00"))
                .andExpect(jsonPath("$[0].assignedTo.name").value("Tom"))
                .andExpect(jsonPath("$[0].doneBy.id").value(lisa.getId().toString()))
                .andExpect(jsonPath("$[0].doneBy.name").value("Lisa"));
    }

    @Test
    void getChoreHistory_noAssignee_returnsNullAssignedTo() throws Exception {
        ChoreCompletion unassigned = new ChoreCompletion(UUID.randomUUID(), MONDAY, dishes, house, null, lisa);
        when(choreService.getChoreHistory(house.getId(), null, null)).thenReturn(List.of(unassigned));

        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assignedTo").isEmpty())
                .andExpect(jsonPath("$[0].doneBy.name").value("Lisa"));
    }

    @Test
    void getChoreHistory_anyEntry_doesNotExposeHouseJoinCodeOrEmails() throws Exception {
        ChoreCompletion covered = new ChoreCompletion(UUID.randomUUID(), MONDAY, dishes, house, tom, lisa);
        when(choreService.getChoreHistory(house.getId(), null, null)).thenReturn(List.of(covered));

        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()))
                .andExpect(jsonPath("$[0].house").doesNotExist())
                .andExpect(jsonPath("$[0].doneBy.email").doesNotExist())
                .andExpect(content().string(not(containsString("ABC123"))))
                .andExpect(content().string(not(containsString("@example.com"))));
    }

    @Test
    void getChoreHistory_bothFilters_passesThemToTheService() throws Exception {
        when(choreService.getChoreHistory(house.getId(), dishes.getId(), lisa.getId())).thenReturn(List.of());

        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId())
                        .param("choreId", dishes.getId().toString())
                        .param("doneById", lisa.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(choreService).getChoreHistory(house.getId(), dishes.getId(), lisa.getId());
    }

    @Test
    void getChoreHistory_houseDoesNotExist_returns404() throws Exception {
        when(choreService.getChoreHistory(house.getId(), null, null)).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getChoreHistory_choreIdIsNotUuid_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()).param("choreId", "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(choreService, never()).getChoreHistory(any(), any(), any());
    }

    @Test
    void getChoreHistory_doneByIdIsNotUuid_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chore-completions", house.getId()).param("doneById", "../admin"))
                .andExpect(status().isBadRequest());

        verify(choreService, never()).getChoreHistory(any(), any(), any());
    }
}
