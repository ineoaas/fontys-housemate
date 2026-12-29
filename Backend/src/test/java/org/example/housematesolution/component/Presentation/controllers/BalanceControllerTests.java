package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Debt;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.services.BalanceService;
import org.example.housematesolution.Presentation.controllers.BalanceController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of BalanceController; the service is mocked
@WebMvcTest(BalanceController.class)
class BalanceControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BalanceService balanceService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User justin = new User(UUID.randomUUID(), "Justin", "justin@example.com", house);
    private final User mia = new User(UUID.randomUUID(), "Mia", "mia@example.com", house);

    @Test
    void getBalances_openDebt_returns200WithFromToAndCents() throws Exception {
        when(balanceService.getBalances(house.getId())).thenReturn(List.of(new Debt(mia, justin, 788)));

        mockMvc.perform(get("/houses/{houseId}/balances", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].from.id").value(mia.getId().toString()))
                .andExpect(jsonPath("$[0].from.name").value("Mia"))
                .andExpect(jsonPath("$[0].to.id").value(justin.getId().toString()))
                .andExpect(jsonPath("$[0].to.name").value("Justin"))
                .andExpect(jsonPath("$[0].amountCents").value(788));
    }

    @Test
    void getBalances_openDebt_doesNotExposeEmailOrJoinCode() throws Exception {
        when(balanceService.getBalances(house.getId())).thenReturn(List.of(new Debt(mia, justin, 788)));

        mockMvc.perform(get("/houses/{houseId}/balances", house.getId()))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString("ABC123"))));
    }

    @Test
    void getBalances_everyoneSquare_returnsEmptyList() throws Exception {
        when(balanceService.getBalances(house.getId())).thenReturn(List.of());

        mockMvc.perform(get("/houses/{houseId}/balances", house.getId()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getBalances_houseDoesNotExist_returns404() throws Exception {
        when(balanceService.getBalances(house.getId())).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/balances", house.getId()))
                .andExpect(status().isNotFound());
    }
}
