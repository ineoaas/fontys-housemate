package org.example.housematesolution.Business.services;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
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

    @Transactional
    public Expense createExpense(UUID houseId, String description, long amountCents,
                                 ExpenseCategory category, UUID paidById, List<UUID> participantIds) {
        House house = houseRepository.findById(houseId)
                .orElseThrow(() -> new HouseNotFoundException(houseId));
        List<User> members = currentMembers(houseId);
        User paidBy = findMember(members, paidById);
        // The payer can be left out, for example when they buy something for the others
        List<User> participants = findParticipants(members, participantIds);

        Expense expense = new Expense(null, description.trim(), amountCents, category,
                LocalDateTime.now(clock), house, paidBy, shareAllocator.splitEvenly(amountCents, participants));
        return expenseRepository.save(expense);
    }

    public List<Expense> getExpenses(UUID houseId) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        return expenseRepository.findByHouseId(houseId);
    }

    // Someone who moved out can't be part of a new expense
    private List<User> currentMembers(UUID houseId) {
        return userRepository.findByHouseId(houseId).stream()
                .filter(member -> member.getMovedOutAt() == null)
                .toList();
    }

    private static List<User> findParticipants(List<User> members, List<UUID> participantIds) {
        if (new HashSet<>(participantIds).size() < participantIds.size()) {
            throw new InvalidSplitException("Someone is in the split twice. Pick each person once.");
        }
        return participantIds.stream()
                .map(id -> findMember(members, id))
                .toList();
    }

    // Looked up within the house, so a user of another house counts as not found
    private static User findMember(List<User> members, UUID userId) {
        return members.stream()
                .filter(member -> member.getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new HousemateNotFoundException(userId));
    }
}
