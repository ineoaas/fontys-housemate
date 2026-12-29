package org.example.housematesolution.Presentation.websocket;

import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Component;

import java.util.UUID;

// Tells a house's open browsers to reload their expenses and balances
@Component
public class ExpenseNotifier {

    static final String CHANGED = "changed";

    private final SimpMessageSendingOperations messaging;

    public ExpenseNotifier(SimpMessageSendingOperations messaging) {
        this.messaging = messaging;
    }

    public static String topicOf(UUID houseId) {
        return "/topic/houses/" + houseId + "/expenses";
    }

    // Called after an expense was saved
    public void expensesChanged(UUID houseId) {
        messaging.convertAndSend(topicOf(houseId), CHANGED);
    }
}
