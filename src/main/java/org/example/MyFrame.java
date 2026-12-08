package org.example;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletionStage;

public class MyFrame extends Frame {

    public static void main(String[] args) {
        new MyFrame();
    }

    private int[] circles;
    private int circlesCount;

    public MyFrame() {
        this.circles = new int[1000];
        this.circlesCount = 0;

        Panel drawPanel = new Panel(){
            public void paint(Graphics g){
                for(int i = 0; i < circlesCount; i++){
                    int[] decoded = PositionAndColor.decode(
                        MyFrame.this.circles[i]
                    );
                    g.setColor(
                        PositionAndColor.byteToColor(decoded[2])
                    );
                    g.fillOval(decoded[0]-5, decoded[1]-5, 10, 10);
                }
            }
        };

        drawPanel.addMouseListener(
            new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    Color color = new Color(
                            (int) (Math.random() * 256),
                            (int) (Math.random() * 256),
                            (int) (Math.random() * 256)
                    );

                    int encoded = PositionAndColor.encode(e.getX(), e.getY(), color);
                    circles[circlesCount] = encoded;
                    circlesCount++;
                    drawPanel.repaint();

                    sendCircle(encoded);
                }
            });

        Panel actionPanel = new Panel();

        Button loadButton = new Button("Load");
        Button saveButton = new Button("Save");

        actionPanel.setLayout(
            new FlowLayout()
        );

        actionPanel.add(loadButton);
        actionPanel.add(saveButton);

        this.setLayout(new BorderLayout());
        this.add(actionPanel, BorderLayout.SOUTH);
        this.add(drawPanel, BorderLayout.CENTER);

        this.setSize(500, 500);
        this.setVisible(true);

        this.addWindowListener(
            new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    WebSocket socket = webSocket;
                    if (socket != null) {
                        socket.sendClose(WebSocket.NORMAL_CLOSURE, "Closing");
                    }
                    dispose();
                }
            }
        );

        loadButton.addActionListener(
            new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    drawPanel.repaint();
                }
            }
        );

        saveButton.addActionListener(
            new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                }
            }
        );

        connectWebSocket();
    }

    private void saveInt(OutputStream os, int value) throws IOException {
        os.write(value);
        os.write(value >> 8);
        os.write(value >> 16);
        os.write(value >> 24);
    }

    private int loadInt(InputStream is) throws IOException{
        int value = is.read();
        value = value | (is.read() << 8);
        value = value | (is.read() << 16);
        value = value | (is.read() << 24);

        return value;
    }
    private volatile WebSocket webSocket;
    private void connectWebSocket(){
        HttpClient client = HttpClient.newHttpClient();

        client.newWebSocketBuilder().buildAsync(URI.create("ws://localhost:8080/ws"), new WebSocket.Listener() {
            @Override
            public void onOpen(WebSocket ws){
                webSocket = ws;
                System.out.println("WebSocket connected");
                WebSocket.Listener.super.onOpen(ws);
            }
            @Override
            public CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean last){
                return WebSocket.Listener.super.onBinary(ws,data,last);
            }
            @Override
            public void onError(WebSocket ws, Throwable error){
                error.printStackTrace();
            }
        })
                .exceptionally(error -> {error.printStackTrace();
                return null;
                });
    }

    private void sendCircle(int value) {
        if (webSocket == null) {
            System.out.println("WebSocket is not connected");
            return;
        }

        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.putInt(value);
        buffer.flip();
        webSocket.sendBinary(buffer, true);
    }

}
