package org.example.client.controller;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import org.example.client.network.*;
import org.example.client.ui.ChatView;
import org.example.model.CallRequest;
import org.example.protocol.*;

public class ChatController implements ClientListener {

    private String              username;
    private ClientSocketManager socketManager;
    private RequestSender       sender;
    private ChatView            chatView;
    private CallController      callController;
    private GroupController     groupController;

    public ChatController(String username) {
        this.username = username;
    }

    public void init(ClientSocketManager sm) {
        this.socketManager = sm;
        this.sender = new RequestSender(sm);
        this.callController = new CallController(username, sender, sm.getHost());
        this.groupController = new GroupController(username, sender);
    }

    public void setChatView(ChatView v) {
        this.chatView = v;
        callController.setChatView(v);
        loadContacts();
    }

    // ---- Actions depuis l'UI ----

    public void sendMessage(String to, String text) {
        sender.sendText(to, text);
        if (chatView != null) {
            chatView.addContact(to);
        }
    }

    public void loadContacts() {
        if (sender != null) {
            sender.requestContacts();
        }
    }

    public void loadHistory(String peer) {
        if (sender != null && peer != null && !peer.isBlank()) {
            sender.requestHistory(peer);
            sender.requestCallHistory(peer);
        }
    }

    public void startAudioCall(String peer) {
        if (peer == null || peer.isBlank()) return;
        callController.initiateCall(peer, CallRequest.CallType.AUDIO);
        if (chatView != null) chatView.addContact(peer);
    }

    public void startVideoCall(String peer) {
        if (peer == null || peer.isBlank()) return;
        callController.initiateCall(peer, CallRequest.CallType.VIDEO);
        if (chatView != null) chatView.addContact(peer);
    }

    public void endCall() {
        callController.endCall();
    }

    public void logout() {
        sender.logout();
    }

    public void sendFile(String to, String fileName,
                         String fileType, byte[] data) {
        sender.sendFile(to, fileName, fileType, data);
        if (chatView != null) {
            chatView.addContact(to);
        }
    }

    @Override
    public void onFileReceived(FileMessage fm) {
        Platform.runLater(() -> {
            if (chatView != null) {
                chatView.addContact(fm.getSender());
                chatView.appendFile(fm.getSender(), fm.getFileName(),
                        fm.getFileType(), fm.getData(), false);
            }
        });
    }

    // ---- Callbacks réseau ----

    @Override
    public void onMessage(Message msg) {
        Platform.runLater(() -> {
            switch (msg.getType()) {
                case TEXT:
                    if (chatView != null) {
                        chatView.addContact(msg.getSender());
                        chatView.appendMessage(msg.getSender(),
                                msg.getContent(), false);
                    }
                    break;
                case USER_LIST:
                    if (chatView != null)
                        chatView.updateUserList(msg.getContent());
                    break;
                case CONTACTS_RESPONSE:
                    if (chatView != null)
                        chatView.updateSavedContacts(msg.getContent());
                    break;
                case HISTORY_RESPONSE:
                    if (chatView != null)
                        chatView.setConversationHistory(msg.getReceiver(), msg.getContent());
                    break;
                case CALL_HISTORY_RESPONSE:
                    if (chatView != null)
                        chatView.setCallHistory(msg.getReceiver(), msg.getContent());
                    break;
                case CALL_ACCEPT:
                    callController.onCallAccepted(msg);
                    break;
                case CALL_REJECT:
                    callController.onCallRejected(msg);
                    break;
                case CALL_END:
                    callController.onCallEnded(msg);
                    break;
                default:
                    break;
            }
        });
    }

    @Override
    public void onCallRequest(CallRequest req) {
        Platform.runLater(() -> {
            if (chatView != null) chatView.addContact(req.getCaller());
            callController.onIncomingCall(req);
        });
    }


    @Override
    public void onDisconnected() {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Connexion perdue");
            alert.setContentText("La connexion avec le serveur a été interrompue.");
            alert.showAndWait();
        });
    }

    public String getUsername() { return username; }
}
