package utpPJ.circles;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;
@Component
public class CircleWebSocketHandler extends BinaryWebSocketHandler {

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        System.out.println("Connected: " + session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        System.out.println("Disconnected: " + session.getId());
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession sender, BinaryMessage message) throws IOException {
        ByteBuffer payload = message.getPayload();
        if (payload.remaining() != 4) {
            return;
        }

        byte[] data = new byte[4];
        payload.get(data);

        ByteBuffer outgoingPayload = ByteBuffer.wrap(data);
        BinaryMessage outgoing = new BinaryMessage(outgoingPayload);

        for (WebSocketSession session : sessions) {
            if (session.isOpen() && !session.equals(sender)) {
                try {
                    outgoingPayload.rewind();
                    session.sendMessage(outgoing);
                } catch (IOException error) {
                    System.err.println("Failed to send to session " + session.getId()
                            + ": " + error.getMessage());
                }

            }
        }
    }
}
