package org.example.server.service;

import org.example.protocol.*;
import org.example.server.core.ClientHandler;

import java.util.Map;

public class AuthService {

    private Map<String, ClientHandler> clients;
    private ClientHandler              self;

    public AuthService(Map<String, ClientHandler> clients, ClientHandler self) {
        this.clients = clients;
        this.self    = self;
    }

    public String login(String username) {
        clients.put(username, self);
        self.setUsername(username);
        System.out.println("[AUTH] " + username + " connecté.");
        broadcastUserList();
        return username;
    }

    public void broadcastUserList() {
        String csv = String.join(",", clients.keySet());
        Message msg = new Message(MessageType.USER_LIST, "SERVER", null, csv);
        for (ClientHandler ch : clients.values()) {
            ch.sendObject(msg);
        }
    }
}