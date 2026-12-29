package org.example.housematesolution.Business.domain.expense;

import org.example.housematesolution.Business.domain.JoinOrder;
import org.example.housematesolution.Business.domain.User;

import java.util.ArrayList;
import java.util.List;

// Splits an amount evenly without losing a cent (largest remainder method)
public class ShareAllocator {

    // Everyone pays the rounded down share; the cents left over go to whoever joined first
    public List<ExpenseShare> splitEvenly(long amountCents, List<User> participants) {
        if (participants.isEmpty()) {
            throw new IllegalArgumentException("An expense needs at least one person to split with");
        }
        List<User> inJoinOrder = participants.stream().sorted(JoinOrder.JOIN_ORDER).toList();
        long baseShare = amountCents / inJoinOrder.size();
        long centsLeft = amountCents % inJoinOrder.size();

        List<ExpenseShare> shares = new ArrayList<>();
        for (int i = 0; i < inJoinOrder.size(); i++) {
            long extraCent = i < centsLeft ? 1 : 0;
            shares.add(new ExpenseShare(null, inJoinOrder.get(i), baseShare + extraCent));
        }
        return shares;
    }
}
