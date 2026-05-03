package org.example.client.media;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.example.utils.Constants;

import java.io.*;
import java.net.*;
import java.util.Arrays;

public class VideoPlayer implements Runnable {

    private ImageView        display;
    private volatile boolean running = true;
    private DatagramSocket   socket;
    private int              actualPort;

    public VideoPlayer(ImageView display) throws Exception {
        this.display    = display;
        this.socket     = new DatagramSocket(0);
        this.actualPort = socket.getLocalPort();
        System.out.println("[VideoPlayer] écoute sur port " + actualPort);
    }

    public int getPort() { return actualPort; }

    @Override
    public void run() {
        try {
            byte[] buf = new byte[65507];
            System.out.println("[VideoPlayer] Prêt à recevoir vidéo");

            while (running) {
                DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                socket.receive(pkt);

                byte[] data = pkt.getData();
                int    len  = pkt.getLength();
                if (len < 4) continue;

                int nameLen   = java.nio.ByteBuffer.wrap(data, 0, 4).getInt();
                int imgOffset = 4 + nameLen;
                if (imgOffset >= len) continue;

                byte[] imgData = Arrays.copyOfRange(data, imgOffset, len);
                ByteArrayInputStream bais = new ByteArrayInputStream(imgData);

                Platform.runLater(() -> {
                    try {
                        Image img = new Image(bais);
                        if (!img.isError() && display != null) {
                            display.setImage(img);
                            display.setFitWidth(Constants.VIDEO_W);
                            display.setFitHeight(Constants.VIDEO_H);
                            display.setPreserveRatio(true);
                        }
                    } catch (Exception ignored) {}
                });
            }
        } catch (Exception e) {
            if (running) e.printStackTrace();
        } finally {
            if (socket != null && !socket.isClosed()) socket.close();
            System.out.println("[VideoPlayer] Arrêté");
        }
    }

    public void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) socket.close();
    }
}