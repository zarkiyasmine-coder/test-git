package org.example.server.service;

import org.example.model.Group;
import org.example.protocol.*;
import org.example.server.core.ClientHandler;
import org.example.server.core.GroupManager;

import java.util.Map;

public class GroupService {

    private Map<String, ClientHandler> clients;
    private GroupManager               groupManager;

    public GroupService(Map<String, ClientHandler> clients, GroupManager gm) {
        this.clients      = clients;
        this.groupManager = gm;
    }

    public void handle(Message msg) {
        switch (msg.getType()) {
            case GROUP_CREATE:
                createGroup(msg);
                break;
            case GROUP_ADD_MEMBER:
                addMember(msg);
                break;
            case GROUP_REMOVE_MEMBER:
                removeMember(msg);
                break;
            case GROUP_MESSAGE:
                broadcastToGroup(msg);
                break;
            default:
                break;
        }
    }

    private void createGroup(Message msg) {
        Group g = groupManager.createGroup(msg.getContent(), msg.getSender());
        System.out.println("[GROUP] Créé : " + g.getName() + " par " + msg.getSender());
        // Confirmer au créateur
        ClientHandler creator = clients.get(msg.getSender());
        if (creator != null) {
            creator.sendObject(new Message(MessageType.INFO,
                    "SERVER", msg.getSender(),
                    "GROUP_ID:" + g.getId()));
        }
    }

    private void addMember(Message msg) {
        // content = "groupId:username"
        String[] parts = msg.getContent().split(":");
        if (parts.length < 2) return;
        Group g = groupManager.getGroup(parts[0]);
        if (g != null) {
            g.addMember(parts[1]);
            System.out.println("[GROUP] " + parts[1] + " ajouté à " + g.getName());
        }
    }

    private void removeMember(Message msg) {
        String[] parts = msg.getContent().split(":");
        if (parts.length < 2) return;
        Group g = groupManager.getGroup(parts[0]);
        if (g != null) g.removeMember(parts[1]);
    }

    private void broadcastToGroup(Message msg) {
        String groupId = msg.getGroupId();
        if (groupId == null) return;
        Group g = groupManager.getGroup(groupId);
        if (g == null) return;
        for (String member : g.getMembers()) {
            if (!member.equals(msg.getSender())) {
                ClientHandler ch = clients.get(member);
                if (ch != null) ch.sendObject(msg);
            }
        }
    }
}