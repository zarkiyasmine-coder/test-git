package org.example.client.network;

import org.example.protocol.*;
import org.example.model.CallRequest;
import org.example.utils.Constants;

import java.io.*;
import java.net.Socket;

/**
 * Gère la connexion TCP avec le serveur.
 * Sépare l'I/O réseau de la logique UI.
 */
public class ClientSocketManager {

    private Socket             socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;
    private String             username;
    private ClientListener     listener;
    private String host;

    public ClientSocketManager(String username, String host,
                               int port, ClientListener listener)
            throws IOException {
        this.username = username;
        this.listener = listener;
        this.host = host;

        socket = new Socket(host, port);
        out    = new ObjectOutputStream(socket.getOutputStream());
        in     = new ObjectInputStream(socket.getInputStream());

        // LOGIN
        send(new Message(MessageType.LOGIN, username, null, username));

        // Thread de réception
        new Thread(this::receiveLoop, "receiver-" + username).start();
    }

    public synchronized void send(Object obj) {
        try {
            out.writeObject(obj);
            out.flush();
            out.reset();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void receiveLoop() {
        try {
            Object obj;
            while ((obj = in.readObject()) != null) {
                final Object received = obj;
                if (received instanceof Message) {
                    listener.onMessage((Message) received);
                } else if (received instanceof CallRequest) {
                    listener.onCallRequest((CallRequest) received);
                } else if (received instanceof FileMessage) {
                    listener.onFileReceived((FileMessage) received);
                }
            }
        } catch (Exception e) {
            listener.onDisconnected();
        }
    }

    public void disconnect() {
        send(new Message(MessageType.LOGOUT, username, null, ""));
        try { socket.close(); } catch (IOException ignored) {}
    }



    public String getUsername() { return username; }

    public String getHost() {
        return host;
    }
}