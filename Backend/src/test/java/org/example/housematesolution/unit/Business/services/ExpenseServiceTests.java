package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.exceptions.HousemateNotFoundException;
import org.example.housematesolution.Business.exceptions.InvalidSplitException;
import org.example.housematesolution.Business.repositories.ExpenseRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.repositories.UserRepository;
import org.example.housematesolution.Business.services.ExpenseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpenseServiceTests {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 18, 30);
    private static final LocalDateTime JOINED = LocalDateTime.of(2026, 9, 1, 12, 0);

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final User justin = member("Justin", 0, null);
    private final User mia = member("Mia", 1, null);
    private final User movedOut = member("Olga", 2, NOW.minusDays(3));

    private ExpenseRepository expenseRepository;
    private HouseRepository houseRepository;
    private ExpenseService expenseService;

    @BeforeEach
    void setUp() {
        expenseRepository = mock(ExpenseRepository.class);
        houseRepository = mock(HouseRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        expenseService = new ExpenseService(expenseRepository, houseRepository, userRepository, fixedClock);

        when(houseRepository.findById(house.getId())).thenReturn(Optional.of(house));
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(justin, mia, movedOut));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(call -> call.getArgument(0));
    }

    private User member(String name, int joinedAfterDays, LocalDateTime movedOutAt) {
        return new User(UUID.randomUUID(), name, name + "@example.com", house,
                JOINED.plusDays(joinedAfterDays), movedOutAt);
    }

    private Expense createWeeklyShop(UUID houseId, UUID paidById) {
        return expenseService.createExpense(houseId, "Weekly shop", 1850, ExpenseCategory.GROCERIES, paidById,
                List.of(justin.getId(), mia.getId()));
    }

    private Expense savedExpense() {
        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(captor.capture());
        return captor.getValue();
    }

    // ---------- createExpense ----------

    @Test
    void createExpense_validInput_savesAllFields() {
        createWeeklyShop(house.getId(), mia.getId());

        Expense saved = savedExpense();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getDescription()).isEqualTo("Weekly shop");
        assertThat(saved.getAmountCents()).isEqualTo(1850);
        assertThat(saved.getCategory()).isEqualTo(ExpenseCategory.GROCERIES);
        assertThat(saved.getHouse()).isSameAs(house);
        assertThat(saved.getPaidBy()).isSameAs(mia);
    }

    @Test
    void createExpense_validInput_setsSpentAtToNow() {
        createWeeklyShop(house.getId(), justin.getId());

        assertThat(savedExpense().getSpentAt()).isEqualTo(NOW);
    }

    @Test
    void createExpense_validInput_returnsExpenseAsSavedByRepository() {
        Expense stored = new Expense(UUID.randomUUID(), "Weekly shop", 1850, ExpenseCategory.GROCERIES, NOW, house, justin,
                List.of(new ExpenseShare(null, justin, 1850)));
        when(expenseRepository.save(any(Expense.class))).thenReturn(stored);

        Expense result = createWeeklyShop(house.getId(), justin.getId());

        assertThat(result).isSameAs(stored);
    }

    @Test
    void createExpense_descriptionWithSpacesAndCapitals_trimsAndKeepsCapitals() {
        expenseService.createExpense(house.getId(), "  IKEA Lamp ", 1850, ExpenseCategory.HOUSEHOLD, justin.getId(),
                List.of(justin.getId()));

        assertThat(savedExpense().getDescription()).isEqualTo("IKEA Lamp");
    }

    @Test
    void createExpense_houseDoesNotExist_throwsAndSavesNothing() {
        UUID unknownHouse = UUID.randomUUID();

        assertThatThrownBy(() -> createWeeklyShop(unknownHouse, justin.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    // The repository only lists this house's users, so an unknown id and an outsider look the same
    @Test
    void createExpense_payerNotInHouse_throwsAndSavesNothing() {
        UUID outsider = UUID.randomUUID();

        assertThatThrownBy(() -> createWeeklyShop(house.getId(), outsider))
                .isInstanceOf(HousemateNotFoundException.class);

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    @Test
    void createExpense_payerMovedOut_throwsAndSavesNothing() {
        assertThatThrownBy(() -> createWeeklyShop(house.getId(), movedOut.getId()))
                .isInstanceOf(HousemateNotFoundException.class);

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    // ---------- createExpense: even split ----------

    private Expense splitBetween(User paidBy, long amountCents, UUID... participantIds) {
        return expenseService.createExpense(house.getId(), "Weekly shop", amountCents, ExpenseCategory.GROCERIES,
                paidBy.getId(), List.of(participantIds));
    }

    @Test
    void createExpense_unevenAmount_savesSharesWithExtraCentForWhoJoinedFirst() {
        splitBetween(mia, 1851, mia.getId(), justin.getId());

        List<ExpenseShare> shares = savedExpense().getShares();
        assertThat(shares).extracting(ExpenseShare::getUser).containsExactly(justin, mia);
        assertThat(shares).extracting(ExpenseShare::getAmountCents).containsExactly(926L, 925L);
    }

    @Test
    void createExpense_payerNotInSplit_savesOnlySharesOfParticipants() {
        splitBetween(justin, 1850, mia.getId());

        Expense saved = savedExpense();
        assertThat(saved.getPaidBy()).isSameAs(justin);
        assertThat(saved.getShares()).extracting(ExpenseShare::getUser).containsExactly(mia);
    }

    @Test
    void createExpense_sameParticipantTwice_throwsAndSavesNothing() {
        assertThatThrownBy(() -> splitBetween(justin, 1850, mia.getId(), mia.getId()))
                .isInstanceOf(InvalidSplitException.class)
                .hasMessage("Someone is in the split twice. Pick each person once.");

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    @Test
    void createExpense_participantNotInHouse_throwsAndSavesNothing() {
        assertThatThrownBy(() -> splitBetween(justin, 1850, justin.getId(), UUID.randomUUID()))
                .isInstanceOf(HousemateNotFoundException.class);

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    @Test
    void createExpense_participantMovedOut_throwsAndSavesNothing() {
        assertThatThrownBy(() -> splitBetween(justin, 1850, justin.getId(), movedOut.getId()))
                .isInstanceOf(HousemateNotFoundException.class);

        verify(expenseRepository, never()).save(any(Expense.class));
    }

    // ---------- getExpenses ----------

    @Test
    void getExpenses_houseExists_returnsExpensesInRepositoryOrder() {
        Expense newest = new Expense(UUID.randomUUID(), "Pizza", 2750, ExpenseCategory.TAKEAWAY, NOW, house, mia,
                List.of(new ExpenseShare(null, mia, 2750)));
        Expense oldest = new Expense(UUID.randomUUID(), "Internet", 3400, ExpenseCategory.BILLS, NOW.minusDays(1), house, justin,
                List.of(new ExpenseShare(null, justin, 3400)));
        when(expenseRepository.findByHouseId(house.getId())).thenReturn(List.of(newest, oldest));

        List<Expense> result = expenseService.getExpenses(house.getId());

        assertThat(result).containsExactly(newest, oldest);
    }

    @Test
    void getExpenses_houseDoesNotExist_throwsWithoutQueryingExpenses() {
        UUID unknownHouse = UUID.randomUUID();

        assertThatThrownBy(() -> expenseService.getExpenses(unknownHouse))
                .isInstanceOf(HouseNotFoundException.class);

        verify(expenseRepository, never()).findByHouseId(any(UUID.class));
    }
}
