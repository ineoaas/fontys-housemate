package org.example.housematesolution.Presentation.websocket;

import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Component;

import java.util.UUID;

// Tells a house's open browsers to reload their chores
@Component
public class ChoreNotifier {

    static final String CHANGED = "changed";

    private final SimpMessageSendingOperations messaging;

    public ChoreNotifier(SimpMessageSendingOperations messaging) {
        this.messaging = messaging;
    }

    public static String topicOf(UUID houseId) {
        return "/topic/houses/" + houseId + "/chores";
    }

    // Called after a chore was marked done, covered or swapped
    public void choresChanged(UUID houseId) {
        messaging.convertAndSend(topicOf(houseId), CHANGED);
    }
}
