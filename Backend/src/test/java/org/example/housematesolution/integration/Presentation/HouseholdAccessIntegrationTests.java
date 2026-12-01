package org.example.housematesolution.integration.Presentation;

import com.jayway.jsonpath.JsonPath;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Household access through the whole backend (controller -> service -> repository -> PostgreSQL).
// Two households, A and B: every endpoint that touches household data must only ever return that household's data.
// @Transactional rolls the database back after each test.
//
// The app has no login yet, so "user of household A asks for household B" cannot be expressed.
// Once authentication exists, add a test per endpoint that A's user gets 403/404 on B's URLs.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class HouseholdAccessIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    private String houseA;

    @BeforeEach
    void setUp() throws Exception {
        houseA = createHouse("House A", "Anna", "anna@example.com");
        String houseB = createHouse("House B", "Bob", "bob@example.com");
        createChore(houseA, "Dishes");
        createChore(houseB, "Vacuum");
    }

    private String createHouse(String houseName, String name, String email) throws Exception {
        String body = """
                {"houseName": "%s", "name": "%s", "email": "%s"}
                """.formatted(houseName, name, email);
        String response = mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.houseId");
    }

    private void createChore(String houseId, String name) throws Exception {
        String body = """
                {"name": "%s", "intervalDays": 7, "effort": 2}
                """.formatted(name);
        mockMvc.perform(post("/houses/{houseId}/chores", houseId).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    // ---------- Chores ----------

    @Test
    void getChores_otherHouseHasChores_returnsOnlyOwnChores() throws Exception {
        createChore(houseA, "Trash");

        mockMvc.perform(get("/houses/{houseId}/chores", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("dishes", "trash")));
    }

    @Test
    void getChores_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createChore_unknownHouse_returns404() throws Exception {
        mockMvc.perform(post("/houses/{houseId}/chores", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Dishes", "intervalDays": 7, "effort": 2}
                                """))
                .andExpect(status().isNotFound());
    }

    // Chore names are unique per household, so B's chore must not block A
    @Test
    void createChore_nameExistsOnlyInOtherHouse_returns201() throws Exception {
        mockMvc.perform(post("/houses/{houseId}/chores", houseA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Vacuum", "intervalDays": 7, "effort": 2}
                                """))
                .andExpect(status().isCreated());
    }

    // ---------- Housemates ----------

    @Test
    void getHousemates_otherHouseHasMembers_returnsOnlyOwnMembers() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/housemates", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Anna")));
    }

    @Test
    void getHousemates_anyHouse_doesNotExposeEmails() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/housemates", houseA))
                .andExpect(content().string(not(containsString("@example.com"))));
    }

    @Test
    void getHousemates_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/housemates", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
