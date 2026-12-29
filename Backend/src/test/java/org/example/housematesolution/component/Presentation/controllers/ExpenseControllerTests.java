package org.example.housematesolution.component.Presentation.controllers;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.CustomShare;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.exceptions.HousemateNotFoundException;
import org.example.housematesolution.Business.exceptions.InvalidSplitException;
import org.example.housematesolution.Business.services.ExpenseService;
import org.example.housematesolution.Presentation.controllers.ExpenseController;
import org.example.housematesolution.Presentation.websocket.ExpenseNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP contract of ExpenseController: status codes, JSON and request validation.
// The service is mocked, so only the controller layer runs.
@WebMvcTest(ExpenseController.class)
class ExpenseControllerTests {

    private static final LocalDateTime SPENT_AT = LocalDateTime.of(2026, 11, 25, 18, 30);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseService expenseService;

    @MockitoBean
    private ExpenseNotifier expenseNotifier;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User tom = new User(UUID.randomUUID(), "Tom", "tom@example.com", house);
    private final User mia = new User(UUID.randomUUID(), "Mia", "mia@example.com", house);
    private final Expense weeklyShop = new Expense(UUID.randomUUID(), "Weekly shop", 1850,
            ExpenseCategory.GROCERIES, SPENT_AT, house, tom,
            List.of(new ExpenseShare(null, tom, 925), new ExpenseShare(null, mia, 925)));

    @BeforeEach
    void setUp() {
        when(expenseService.createExpense(any(), anyString(), anyLong(), any(), any(), any())).thenReturn(weeklyShop);
    }

    private ResultActions postExpense(String body) throws Exception {
        return mockMvc.perform(post("/houses/{houseId}/expenses", house.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String body(String description, long amountCents) {
        return """
                {"description": "%s", "amountCents": %d, "category": "GROCERIES", "paidById": "%s",
                 "participantIds": ["%s", "%s"]}
                """.formatted(description, amountCents, tom.getId(), tom.getId(), mia.getId());
    }

    // ---------- POST /houses/{houseId}/expenses ----------

    @Test
    void createExpense_validRequest_returns201WithExpense() throws Exception {
        postExpense(body("Weekly shop", 1850))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(weeklyShop.getId().toString()))
                .andExpect(jsonPath("$.description").value("Weekly shop"))
                .andExpect(jsonPath("$.amountCents").value(1850))
                .andExpect(jsonPath("$.category").value("GROCERIES"))
                .andExpect(jsonPath("$.spentAt").value("2026-11-25T18:30:00"))
                .andExpect(jsonPath("$.paidBy.id").value(tom.getId().toString()))
                .andExpect(jsonPath("$.paidBy.name").value("Tom"))
                .andExpect(jsonPath("$.shares.length()").value(2))
                .andExpect(jsonPath("$.shares[1].housemate.id").value(mia.getId().toString()))
                .andExpect(jsonPath("$.shares[1].housemate.name").value("Mia"))
                .andExpect(jsonPath("$.shares[1].amountCents").value(925));
    }

    @Test
    void createExpense_validRequest_passesEveryFieldToTheService() throws Exception {
        postExpense(body("Weekly shop", 1850));

        verify(expenseService).createExpense(house.getId(), "Weekly shop", 1850,
                ExpenseCategory.GROCERIES, tom.getId(), List.of(tom.getId(), mia.getId()));
    }

    @Test
    void createExpense_validRequest_doesNotExposeEmailOrJoinCode() throws Exception {
        postExpense(body("Weekly shop", 1850))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString("ABC123"))));
    }

    // Boundary values: both sides of each limit in CreateExpenseRequest
    @ParameterizedTest(name = "amountCents={0} -> {1}")
    @CsvSource({
            "-1, 400",
            "0, 400",
            "1, 201",
            "10000000, 201",
            "10000001, 400",
    })
    void createExpense_amountOnBoundary_returnsExpectedStatus(long amountCents, int expectedStatus) throws Exception {
        postExpense(body("Weekly shop", amountCents))
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest(name = "{0} characters -> {1}")
    @CsvSource({
            "1, 201",
            "100, 201",
            "101, 400",
    })
    void createExpense_descriptionLengthOnBoundary_returnsExpectedStatus(int length, int expectedStatus)
            throws Exception {
        postExpense(body("a".repeat(length), 1850))
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest(name = "description=\"{0}\"")
    @ValueSource(strings = {"", "   "})
    void createExpense_blankDescription_returns400WithFieldName(String description) throws Exception {
        postExpense(body(description, 1850))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("description")));
    }

    @Test
    void createExpense_noCategory_returns400() throws Exception {
        postExpense("""
                {"description": "Weekly shop", "amountCents": 1850, "paidById": "%s", "participantIds": ["%s"]}
                """.formatted(tom.getId(), tom.getId()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(expenseService);
    }

    @Test
    void createExpense_unknownCategory_returns400() throws Exception {
        postExpense("""
                {"description": "Weekly shop", "amountCents": 1850, "category": "HOLIDAY", "paidById": "%s",
                 "participantIds": ["%s"]}
                """.formatted(tom.getId(), tom.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_noPayer_returns400() throws Exception {
        postExpense("""
                {"description": "Weekly shop", "amountCents": 1850, "category": "GROCERIES", "participantIds": ["%s"]}
                """.formatted(tom.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_houseDoesNotExist_returns404() throws Exception {
        when(expenseService.createExpense(any(), anyString(), anyLong(), any(), any(), any()))
                .thenThrow(new HouseNotFoundException(house.getId()));

        postExpense(body("Weekly shop", 1850))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_payerNotInHouse_returns404() throws Exception {
        when(expenseService.createExpense(any(), anyString(), anyLong(), any(), any(), any()))
                .thenThrow(new HousemateNotFoundException(tom.getId()));

        postExpense(body("Weekly shop", 1850))
                .andExpect(status().isNotFound());
    }

    // No list, an empty list, and a list with nobody in it
    @ParameterizedTest(name = "participantIds={0}")
    @ValueSource(strings = {"null", "[]", "[null]"})
    void createExpense_noParticipants_returns400WithFieldName(String participantIds) throws Exception {
        postExpense("""
                {"description": "Weekly shop", "amountCents": 1850, "category": "GROCERIES", "paidById": "%s",
                 "participantIds": %s}
                """.formatted(tom.getId(), participantIds))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("participantIds")));
    }

    @Test
    void createExpense_invalidSplit_returns400WithMessage() throws Exception {
        when(expenseService.createExpense(any(), anyString(), anyLong(), any(), any(), any()))
                .thenThrow(new InvalidSplitException("Someone is in the split twice. Pick each person once."));

        postExpense(body("Weekly shop", 1850))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Someone is in the split twice. Pick each person once."));
    }

    // ---------- Live updates ----------

    @Test
    void createExpense_saved_notifiesTheHouseAfterwards() throws Exception {
        postExpense(body("Weekly shop", 1850));

        InOrder inOrder = inOrder(expenseService, expenseNotifier);
        inOrder.verify(expenseService).createExpense(any(), anyString(), anyLong(), any(), any(), any());
        inOrder.verify(expenseNotifier).expensesChanged(house.getId());
    }

    @Test
    void createExpense_refused_notifiesNobody() throws Exception {
        when(expenseService.createExpense(any(), anyString(), anyLong(), any(), any(), any()))
                .thenThrow(new HousemateNotFoundException(tom.getId()));

        postExpense(body("Weekly shop", 1850));

        verifyNoInteractions(expenseNotifier);
    }

    // ---------- POST with a custom split ----------

    // splitFields is the part of the JSON that says how to split
    private ResultActions postSplit(String splitFields) throws Exception {
        return postExpense("""
                {"description": "Weekly shop", "amountCents": 1850, "category": "GROCERIES", "paidById": "%s"%s}
                """.formatted(tom.getId(), splitFields));
    }

    private String customShares(long miasCents) {
        return """
                , "customShares": [{"housemateId": "%s", "amountCents": %d}]""".formatted(mia.getId(), miasCents);
    }

    @Test
    void createExpense_customShares_returns201AndPassesThemToTheService() throws Exception {
        when(expenseService.createCustomExpense(any(), anyString(), anyLong(), any(), any(), any())).thenReturn(weeklyShop);

        postSplit(customShares(1850))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shares.length()").value(2));

        verify(expenseService).createCustomExpense(house.getId(), "Weekly shop", 1850,
                ExpenseCategory.GROCERIES, tom.getId(), List.of(new CustomShare(mia.getId(), 1850)));
    }

    @Test
    void createExpense_customSharesDoNotAddUp_returns400WithMessage() throws Exception {
        when(expenseService.createCustomExpense(any(), anyString(), anyLong(), any(), any(), any()))
                .thenThrow(new InvalidSplitException("The shares add up to €17.00, but the expense is €18.50."));

        postSplit(customShares(1700))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("The shares add up to €17.00, but the expense is €18.50."));
    }

    @Test
    void createExpense_bothKindsOfSplit_returns400AndSavesNothing() throws Exception {
        postSplit(customShares(1850) + ", \"participantIds\": [\"" + mia.getId() + "\"]")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("send either participantIds or customShares")));

        verifyNoInteractions(expenseService);
    }

    @Test
    void createExpense_noKindOfSplit_returns400AndSavesNothing() throws Exception {
        postSplit("")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("send either participantIds or customShares")));

        verifyNoInteractions(expenseService);
    }

    @ParameterizedTest(name = "share of {0} cents -> {1}")
    @CsvSource({
            "0, 400",
            "1, 201",
            "10000000, 201",
            "10000001, 400",
    })
    void createExpense_customShareOnBoundary_returnsExpectedStatus(long amountCents, int expectedStatus) throws Exception {
        when(expenseService.createCustomExpense(any(), anyString(), anyLong(), any(), any(), any())).thenReturn(weeklyShop);

        postSplit(customShares(amountCents))
                .andExpect(status().is(expectedStatus));
    }

    // An empty list, a list with nothing in it, and a share for nobody
    @ParameterizedTest(name = "customShares={0}")
    @ValueSource(strings = {"[]", "[null]", "[{\"amountCents\": 1850}]"})
    void createExpense_incompleteCustomShares_returns400WithFieldName(String customShares) throws Exception {
        postSplit(", \"customShares\": " + customShares)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("customShares")));

        verifyNoInteractions(expenseService);
    }

    // ---------- GET /houses/{houseId}/expenses ----------

    @Test
    void getExpenses_houseHasExpenses_returns200InServiceOrder() throws Exception {
        Expense internet = new Expense(UUID.randomUUID(), "Internet", 3400,
                ExpenseCategory.BILLS, SPENT_AT.minusDays(1), house, tom, List.of(new ExpenseShare(null, tom, 3400)));
        when(expenseService.getExpenses(house.getId())).thenReturn(List.of(weeklyShop, internet));

        mockMvc.perform(get("/houses/{houseId}/expenses", house.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].description").value("Weekly shop"))
                .andExpect(jsonPath("$[1].description").value("Internet"))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString("ABC123"))));
    }

    @Test
    void getExpenses_noExpenses_returnsEmptyList() throws Exception {
        when(expenseService.getExpenses(house.getId())).thenReturn(List.of());

        mockMvc.perform(get("/houses/{houseId}/expenses", house.getId()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getExpenses_houseDoesNotExist_returns404() throws Exception {
        when(expenseService.getExpenses(house.getId())).thenThrow(new HouseNotFoundException(house.getId()));

        mockMvc.perform(get("/houses/{houseId}/expenses", house.getId()))
                .andExpect(status().isNotFound());
    }
}
