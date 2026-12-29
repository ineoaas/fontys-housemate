package org.example.housematesolution.unit.Presentation.websocket;

import org.example.housematesolution.Presentation.websocket.ExpenseNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

// The message broker is mocked, so no server runs
class ExpenseNotifierTests {

    private final SimpMessageSendingOperations messaging = mock(SimpMessageSendingOperations.class);
    private final ExpenseNotifier notifier = new ExpenseNotifier(messaging);

    @Test
    void topicOf_houseId_isThatHousesExpenseTopic() {
        UUID houseId = UUID.fromString("6f1c2a54-3b7e-4d2a-9c1e-8a5b4f3d2e10");

        assertThat(ExpenseNotifier.topicOf(houseId))
                .isEqualTo("/topic/houses/6f1c2a54-3b7e-4d2a-9c1e-8a5b4f3d2e10/expenses");
    }

    @Test
    void expensesChanged_oneHouse_sendsOnlyToThatHousesTopic() {
        UUID houseId = UUID.randomUUID();

        notifier.expensesChanged(houseId);

        verify(messaging).convertAndSend(ExpenseNotifier.topicOf(houseId), "changed");
        verifyNoMoreInteractions(messaging);
    }
}
