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
import org.springframework.test.web.servlet.ResultActions;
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
    private String houseB;
    private String joinCodeA;
    private String joinCodeB;
    private String dishesOfA;
    private String vacuumOfB;
    private String annaOfA;
    private String bobOfB;

    @BeforeEach
    void setUp() throws Exception {
        String responseA = createHouse("House A", "Anna", "anna@example.com");
        String responseB = createHouse("House B", "Bob", "bob@example.com");
        houseA = JsonPath.read(responseA, "$.houseId");
        houseB = JsonPath.read(responseB, "$.houseId");
        joinCodeA = JsonPath.read(responseA, "$.joinCode");
        joinCodeB = JsonPath.read(responseB, "$.joinCode");
        annaOfA = JsonPath.read(responseA, "$.id");
        bobOfB = JsonPath.read(responseB, "$.id");
        dishesOfA = createChore(houseA, "Dishes");
        vacuumOfB = createChore(houseB, "Vacuum");
    }

    // Returns the JSON of the created user (with houseId and joinCode)
    private String createHouse(String houseName, String name, String email) throws Exception {
        String body = """
                {"houseName": "%s", "name": "%s", "email": "%s"}
                """.formatted(houseName, name, email);
        String response = mockMvc.perform(post("/houses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return response;
    }

    // Returns the id of the new chore
    private String createChore(String houseId, String name) throws Exception {
        String body = """
                {"name": "%s", "intervalDays": 7, "effort": 2}
                """.formatted(name);
        String response = mockMvc.perform(post("/houses/{houseId}/chores", houseId).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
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

    // ---------- Chore assignee ----------

    @Test
    void getAssignee_ownChore_returnsMemberOfOwnHouse() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", houseA, dishesOfA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Anna"));
    }

    // A chore of household B asked for through household A's URL counts as not found,
    // so A cannot even learn that the chore exists
    @Test
    void getAssignee_choreOfOtherHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", houseA, vacuumOfB))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("Bob"))));
    }

    @Test
    void getAssignee_unknownChore_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", houseA, UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAssignee_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", UUID.randomUUID(), dishesOfA))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAssignee_anyChore_doesNotExposeEmail() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/assignee", houseA, dishesOfA))
                .andExpect(content().string(not(containsString("@example.com"))));
    }

    // ---------- Chore turn, completions, swaps ----------

    private ResultActions postAs(String path, String houseId, String choreId, String field, String userId) throws Exception {
        return mockMvc.perform(post("/houses/{houseId}/chores/{choreId}/" + path, houseId, choreId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"%s": "%s"}
                        """.formatted(field, userId)));
    }

    @Test
    void getTurn_ownChore_returnsMemberOfOwnHouse() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/turn", houseA, dishesOfA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.name").value("Anna"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void getTurn_choreOfOtherHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/turn", houseA, vacuumOfB))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("Bob"))));
    }

    // The whole flow through Postgres: completing it makes the turn DONE and earns a credit
    @Test
    void completeChore_ownMember_turnIsDoneAndMemberHasACredit() throws Exception {
        postAs("completions", houseA, dishesOfA, "doneById", annaOfA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.doneBy.name").value("Anna"));

        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/turn", houseA, dishesOfA))
                .andExpect(jsonPath("$.status").value("DONE"));
        mockMvc.perform(get("/houses/{houseId}/credits", houseA))
                .andExpect(jsonPath("$[0].credits").value(1));
    }

    @Test
    void completeChore_secondTimeInSamePeriod_returns409() throws Exception {
        postAs("completions", houseA, dishesOfA, "doneById", annaOfA).andExpect(status().isCreated());

        postAs("completions", houseA, dishesOfA, "doneById", annaOfA)
                .andExpect(status().isConflict());
    }

    @Test
    void completeChore_choreOfOtherHouse_returns404() throws Exception {
        postAs("completions", houseA, vacuumOfB, "doneById", annaOfA)
                .andExpect(status().isNotFound());
    }

    // A user of household B cannot be logged as having done household A's chore
    @Test
    void completeChore_userOfOtherHouse_returns404AndLogsNothing() throws Exception {
        postAs("completions", houseA, dishesOfA, "doneById", bobOfB)
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/houses/{houseId}/chores/{choreId}/turn", houseA, dishesOfA))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void requestSwap_choreOfOtherHouse_returns404() throws Exception {
        postAs("swaps", houseA, vacuumOfB, "requestedById", annaOfA)
                .andExpect(status().isNotFound());
    }

    // Anna is the only member of house A, so there is nobody to pass the chore to
    @Test
    void requestSwap_onlyMember_returns409() throws Exception {
        postAs("swaps", houseA, dishesOfA, "requestedById", annaOfA)
                .andExpect(status().isConflict());
    }

    // ---------- Chore history ----------

    @Test
    void getChoreHistory_ownCompletion_returnsItWithChoreNameAndWhoDidIt() throws Exception {
        postAs("completions", houseA, dishesOfA, "doneById", annaOfA).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/chore-completions", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].choreName", containsInAnyOrder("dishes")))
                .andExpect(jsonPath("$[0].doneBy.name").value("Anna"))
                .andExpect(content().string(not(containsString("@example.com"))));
    }

    // House A cannot see house B's history, not even by filtering on B's chore or housemate
    @Test
    void getChoreHistory_otherHouseCompletedChore_isNeverVisibleToOwnHouse() throws Exception {
        postAs("completions", houseB, vacuumOfB, "doneById", bobOfB).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/chore-completions", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/houses/{houseId}/chore-completions", houseA).param("choreId", vacuumOfB))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/houses/{houseId}/chore-completions", houseA).param("doneById", bobOfB))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getChoreHistory_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/chore-completions", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // ---------- Credits ----------

    @Test
    void getCredits_otherHouseHasMembers_returnsOnlyOwnMembers() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/credits", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Anna")));
    }

    @Test
    void getCredits_otherHouseCompletedChore_doesNotCountForOwnHouse() throws Exception {
        postAs("completions", houseB, vacuumOfB, "doneById", bobOfB).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/credits", houseA))
                .andExpect(jsonPath("$[0].credits").value(0));
    }

    @Test
    void getCredits_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/credits", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // ---------- Expenses ----------

    private ResultActions postExpense(String houseId, String description, String paidById) throws Exception {
        return postExpense(houseId, description, paidById, paidById);
    }

    private ResultActions postExpense(String houseId, String description, String paidById, String participantId)
            throws Exception {
        return mockMvc.perform(post("/houses/{houseId}/expenses", houseId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"description": "%s", "amountCents": 1850, "category": "GROCERIES", "paidById": "%s",
                         "participantIds": ["%s"]}
                        """.formatted(description, paidById, participantId)));
    }

    @Test
    void getExpenses_otherHouseHasExpenses_returnsOnlyOwnExpenses() throws Exception {
        postExpense(houseA, "Shop of A", annaOfA).andExpect(status().isCreated());
        postExpense(houseB, "Shop of B", bobOfB).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].description", containsInAnyOrder("Shop of A")))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString(joinCodeA))));
    }

    @Test
    void getExpenses_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/expenses", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_payerOfOtherHouse_returns404AndSavesNothing() throws Exception {
        postExpense(houseA, "Sneaky shop", bobOfB).andExpect(status().isNotFound());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(jsonPath("$.length()").value(0));
    }

    // A user of household B cannot be given a share of household A's expense
    @Test
    void createExpense_participantOfOtherHouse_returns404AndSavesNothing() throws Exception {
        postExpense(houseA, "Sneaky shop", annaOfA, bobOfB).andExpect(status().isNotFound());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions postCustomExpense(String houseId, String paidById, String housemateId, long amountCents)
            throws Exception {
        return mockMvc.perform(post("/houses/{houseId}/expenses", houseId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"description": "Custom shop", "amountCents": 1850, "category": "GROCERIES", "paidById": "%s",
                         "customShares": [{"housemateId": "%s", "amountCents": %d}]}
                        """.formatted(paidById, housemateId, amountCents)));
    }

    // The whole flow through Postgres: typed amounts come back as the stored shares
    @Test
    void createExpense_customShares_areStoredAndListed() throws Exception {
        postCustomExpense(houseA, annaOfA, annaOfA, 1850).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(jsonPath("$[0].shares.length()").value(1))
                .andExpect(jsonPath("$[0].shares[0].housemate.name").value("Anna"))
                .andExpect(jsonPath("$[0].shares[0].amountCents").value(1850));
    }

    @Test
    void createExpense_customShareForPersonOfOtherHouse_returns404AndSavesNothing() throws Exception {
        postCustomExpense(houseA, annaOfA, bobOfB, 1850).andExpect(status().isNotFound());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createExpense_customSharesDoNotAddUp_returns400AndSavesNothing() throws Exception {
        postCustomExpense(houseA, annaOfA, annaOfA, 1700).andExpect(status().isBadRequest());

        mockMvc.perform(get("/houses/{houseId}/expenses", houseA))
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- Balances ----------

    // Returns the id of the new housemate
    private String joinHouse(String joinCode, String name, String email) throws Exception {
        String response = mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("""
                        {"joinCode": "%s", "name": "%s", "email": "%s"}
                        """.formatted(joinCode, name, email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    // The whole flow through Postgres; house B has a debt too, but only its own house sees it
    @Test
    void getBalances_bothHousesHaveDebts_returnsOnlyOwnDebts() throws Exception {
        String arthurOfA = joinHouse(joinCodeA, "Arthur", "arthur@example.com");
        String bellaOfB = joinHouse(joinCodeB, "Bella", "bella@example.com");
        postExpense(houseA, "Shop of A", annaOfA, arthurOfA).andExpect(status().isCreated());
        postExpense(houseB, "Shop of B", bobOfB, bellaOfB).andExpect(status().isCreated());

        mockMvc.perform(get("/houses/{houseId}/balances", houseA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].from.name").value("Arthur"))
                .andExpect(jsonPath("$[0].to.name").value("Anna"))
                .andExpect(jsonPath("$[0].amountCents").value(1850))
                .andExpect(content().string(not(containsString("@example.com"))));
    }

    @Test
    void getBalances_unknownHouse_returns404() throws Exception {
        mockMvc.perform(get("/houses/{houseId}/balances", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // ---------- Sessions (log back in) ----------

    private ResultActions createSession(String email, String joinCode) throws Exception {
        return mockMvc.perform(post("/sessions").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "joinCode": "%s"}
                """.formatted(email, joinCode)));
    }

    @Test
    void createSession_ownEmailAndOwnJoinCode_returnsOwnHouse() throws Exception {
        createSession("anna@example.com", joinCodeA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.houseId").value(houseA))
                .andExpect(jsonPath("$.name").value("Anna"));
    }

    // A housemate of A who knows B's join code must not get into B
    @Test
    void createSession_ownEmailWithOtherHousesJoinCode_returns401() throws Exception {
        createSession("anna@example.com", joinCodeB)
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(not(containsString("House B"))));
    }

    @Test
    void createSession_unknownEmail_returns401() throws Exception {
        createSession("nobody@example.com", joinCodeA)
                .andExpect(status().isUnauthorized());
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
