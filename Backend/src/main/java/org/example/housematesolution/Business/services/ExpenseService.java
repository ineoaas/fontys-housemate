package org.example.housematesolution.Business.services;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.CustomShare;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.domain.expense.ShareAllocator;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.exceptions.HousemateNotFoundException;
import org.example.housematesolution.Business.exceptions.InvalidSplitException;
import org.example.housematesolution.Business.repositories.ExpenseRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final HouseRepository houseRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final ShareAllocator shareAllocator = new ShareAllocator();

    public ExpenseService(ExpenseRepository expenseRepository, HouseRepository houseRepository,
                          UserRepository userRepository, Clock clock) {
        this.expenseRepository = expenseRepository;
        this.houseRepository = houseRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    // Splits the amount evenly over the participants
    @Transactional
    public Expense createExpense(UUID houseId, String description, long amountCents,
                                 ExpenseCategory category, UUID paidById, List<UUID> participantIds) {
        House house = findHouse(houseId);
        List<User> members = currentMembers(houseId);
        User paidBy = findMember(members, paidById);
        // The payer can be left out, for example when they buy something for the others
        checkNobodyTwice(participantIds);
        List<User> participants = participantIds.stream()
                .map(id -> findMember(members, id))
                .toList();

        return save(description, amountCents, category, house, paidBy,
                shareAllocator.splitEvenly(amountCents, participants));
    }

    // Everyone pays the amount that was typed for them
    @Transactional
    public Expense createCustomExpense(UUID houseId, String description, long amountCents,
                                       ExpenseCategory category, UUID paidById, List<CustomShare> customShares) {
        House house = findHouse(houseId);
        List<User> members = currentMembers(houseId);
        User paidBy = findMember(members, paidById);
        checkNobodyTwice(customShares.stream().map(CustomShare::housemateId).toList());
        List<ExpenseShare> shares = customShares.stream()
                .map(share -> new ExpenseShare(null, findMember(members, share.housemateId()), share.amountCents()))
                .toList();
        checkAddsUp(shares, amountCents);

        return save(description, amountCents, category, house, paidBy, shares);
    }

    public List<Expense> getExpenses(UUID houseId) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        return expenseRepository.findByHouseId(houseId);
    }

    private Expense save(String description, long amountCents, ExpenseCategory category,
                         House house, User paidBy, List<ExpenseShare> shares) {
        Expense expense = new Expense(null, description.trim(), amountCents, category,
                LocalDateTime.now(clock), house, paidBy, shares);
        return expenseRepository.save(expense);
    }

    private House findHouse(UUID houseId) {
        return houseRepository.findById(houseId)
                .orElseThrow(() -> new HouseNotFoundException(houseId));
    }

    // Someone who moved out can't be part of a new expense
    private List<User> currentMembers(UUID houseId) {
        return userRepository.findByHouseId(houseId).stream()
                .filter(member -> member.getMovedOutAt() == null)
                .toList();
    }

    private static void checkNobodyTwice(List<UUID> housemateIds) {
        if (new HashSet<>(housemateIds).size() < housemateIds.size()) {
            throw new InvalidSplitException("Someone is in the split twice. Pick each person once.");
        }
    }

    // Expense checks this too, but the user needs a message that says what is wrong
    private static void checkAddsUp(List<ExpenseShare> shares, long amountCents) {
        long sharesTotal = shares.stream().mapToLong(ExpenseShare::getAmountCents).sum();
        if (sharesTotal != amountCents) {
            throw new InvalidSplitException("The shares add up to " + inEuros(sharesTotal)
                    + ", but the expense is " + inEuros(amountCents) + ".");
        }
    }

    // 1850 becomes "€18.50"
    private static String inEuros(long amountCents) {
        return "€%d.%02d".formatted(amountCents / 100, amountCents % 100);
    }

    // Looked up within the house, so a user of another house counts as not found
    private static User findMember(List<User> members, UUID userId) {
        return members.stream()
                .filter(member -> member.getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new HousemateNotFoundException(userId));
    }
}
