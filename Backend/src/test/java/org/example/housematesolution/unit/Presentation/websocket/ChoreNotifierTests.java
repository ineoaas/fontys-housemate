package org.example.housematesolution.unit.Presentation.websocket;

import org.example.housematesolution.Presentation.websocket.ChoreNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

// The message broker is mocked, so no server runs
class ChoreNotifierTests {

    private final SimpMessageSendingOperations messaging = mock(SimpMessageSendingOperations.class);
    private final ChoreNotifier notifier = new ChoreNotifier(messaging);

    @Test
    void topicOf_houseId_isThatHousesChoreTopic() {
        UUID houseId = UUID.fromString("6f1c2a54-3b7e-4d2a-9c1e-8a5b4f3d2e10");

        assertThat(ChoreNotifier.topicOf(houseId)).isEqualTo("/topic/houses/6f1c2a54-3b7e-4d2a-9c1e-8a5b4f3d2e10/chores");
    }

    @Test
    void choresChanged_oneHouse_sendsOnlyToThatHousesTopic() {
        UUID houseId = UUID.randomUUID();

        notifier.choresChanged(houseId);

        verify(messaging).convertAndSend(ChoreNotifier.topicOf(houseId), "changed");
        verifyNoMoreInteractions(messaging);
    }
}
