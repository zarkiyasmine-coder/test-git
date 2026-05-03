package org.example.client.controller;

import org.example.client.network.RequestSender;
import org.example.protocol.*;

public class GroupController {

    private String        username;
    private RequestSender sender;

    public GroupController(String username, RequestSender sender) {
        this.username = username;
        this.sender   = sender;
    }

    public void createGroup(String groupName) {
        sender.sendMessage(new Message(MessageType.GROUP_CREATE,
                username, null, groupName));  // sendMessage ← pas sendFile
    }

    public void addMember(String groupId, String memberUsername) {
        sender.sendMessage(new Message(MessageType.GROUP_ADD_MEMBER,
                username, null, groupId + ":" + memberUsername));
    }

    public void sendGroupMessage(String groupId, String text) {
        Message msg = new Message(MessageType.GROUP_MESSAGE,
                username, null, text);
        msg.setGroupId(groupId);
        sender.sendMessage(msg);  // ← sendMessage pas sendFile
    }
}