package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.HousemateCredits;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.controllers.CreditsController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of CreditsController. The service is mocked, so only the controller layer runs.
@WebMvcTest(CreditsController.class)
class CreditsControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChoreService choreService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    @Test
    void getCredits_houseExists_returns200WithCreditsPerHousemate() throws Exception {
        User anna = new User(UUID.randomUUID(), "Anna", "anna@example.com", house);
        User ben = new User(UUID.randomUUID(), "Ben", "ben@example.com", house);
        when(choreService.getCredits(house.getId())).thenReturn(List.of(
                new HousemateCredits(anna, 3), new HousemateCredits(ben, 0)));

        mockMvc.perform(get("/houses/{houseId}/credits", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(anna.getId().toString()))
                .andExpect(jsonPath("$[0].name").value("Anna"))
                .andExpect(jsonPath("$[0].credits").value(3))
                .andExpect(jsonPath("$[1].credits").value(0))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void getCredits_houseDoesNotExist_returns404() throws Exception {
        when(choreService.getCredits(house.getId())).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/credits", house.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getCredits_houseIdIsNotUuid_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/credits", "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(choreService, never()).getCredits(any());
    }
}
