package org.example.housematesolution.integration.Presentation;

import org.example.housematesolution.Presentation.websocket.ChoreNotifier;
import org.example.housematesolution.integration.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

// A real STOMP client against the running backend
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ChoreUpdatesIntegrationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private ChoreNotifier notifier;

    private final UUID houseA = UUID.randomUUID();
    private final UUID houseB = UUID.randomUUID();

    private WebSocketStompClient client;

    @BeforeEach
    void setUp() {
        client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new StringMessageConverter());
    }

    @AfterEach
    void tearDown() {
        client.stop();
    }

    @Test
    void choresChanged_browserSubscribedToItsHouse_receivesChanged() throws Exception {
        StompSession session = connect(new StompSessionHandlerAdapter() {});
        BlockingQueue<String> houseAMessages = subscribe(session, houseA);

        assertThat(sendUntilReceived(houseA, houseAMessages)).isEqualTo("changed");
    }

    @Test
    void choresChanged_otherHouse_browserReceivesNothing() throws Exception {
        StompSession session = connect(new StompSessionHandlerAdapter() {});
        BlockingQueue<String> houseBMessages = subscribe(session, houseB);
        BlockingQueue<String> houseAMessages = subscribe(session, houseA);

        // B subscribed first, so it is active once A receives
        sendUntilReceived(houseA, houseAMessages);
        notifier.choresChanged(houseA);
        assertThat(houseAMessages.poll(5, SECONDS)).isEqualTo("changed");

        assertThat(houseBMessages).isEmpty();
    }

    @Test
    void connect_clientAsksForHeartbeats_serverAgreesToEvery10Seconds() throws Exception {
        CompletableFuture<StompHeaders> connected = new CompletableFuture<>();

        connect(new StompSessionHandlerAdapter() {
            @Override
            public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
                connected.complete(connectedHeaders);
            }
        });

        // [server sends, server expects], in ms
        assertThat(connected.get(5, SECONDS).getHeartbeat()).containsExactly(10_000, 10_000);
    }

    private StompSession connect(StompSessionHandlerAdapter handler) throws Exception {
        return client.connectAsync("ws://localhost:" + port + "/ws", handler).get(5, SECONDS);
    }

    private BlockingQueue<String> subscribe(StompSession session, UUID houseId) {
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        session.subscribe(ChoreNotifier.topicOf(houseId), new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return String.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                messages.add((String) payload);
            }
        });
        return messages;
    }

    // Subscribing is async, so keep sending until a message arrives
    private String sendUntilReceived(UUID houseId, BlockingQueue<String> messages) throws InterruptedException {
        long giveUpAt = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < giveUpAt) {
            notifier.choresChanged(houseId);
            String message = messages.poll(100, MILLISECONDS);
            if (message != null) {
                messages.clear();
                return message;
            }
        }
        throw new AssertionError("No message for house " + houseId + " within 5 seconds");
    }
}
