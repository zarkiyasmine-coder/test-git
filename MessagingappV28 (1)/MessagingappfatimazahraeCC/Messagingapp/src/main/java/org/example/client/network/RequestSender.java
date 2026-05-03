package org.example.client.network;

import org.example.model.CallRequest;
import org.example.protocol.FileMessage;
import org.example.protocol.Message;
import org.example.protocol.MessageType;

public class RequestSender {

    private ClientSocketManager socket;

    public RequestSender(ClientSocketManager socket) {
        this.socket = socket;
    }

    public void sendText(String to, String text) {
        socket.send(new Message(
                MessageType.TEXT,
                socket.getUsername(),
                to,
                text
        ));
    }

    public void requestContacts() {
        socket.send(new Message(
                MessageType.LOAD_CONTACTS,
                socket.getUsername(),
                null,
                ""
        ));
    }

    public void requestHistory(String peer) {
        socket.send(new Message(
                MessageType.LOAD_HISTORY,
                socket.getUsername(),
                peer,
                ""
        ));
    }

    public void requestCallHistory(String peer) {
        socket.send(new Message(
                MessageType.LOAD_CALL_HISTORY,
                socket.getUsername(),
                peer,
                ""
        ));
    }

    public void sendMessage(Message msg) {
        socket.send(msg);
    }

    public void sendCall(CallRequest req) {
        socket.send(req);
    }

    public void acceptCall(String caller, int myAudioPort) {
        socket.send(new Message(
                MessageType.CALL_ACCEPT,
                socket.getUsername(),
                caller,
                String.valueOf(myAudioPort)
        ));
    }

    public void rejectCall(String caller) {
        socket.send(new Message(
                MessageType.CALL_REJECT,
                socket.getUsername(),
                caller,
                "REJECT"
        ));
    }

    public void endCall(String peer) {
        socket.send(new Message(
                MessageType.CALL_END,
                socket.getUsername(),
                peer,
                "END"
        ));
    }

    public void registerAudioPort(String peer, int audioPort) {
        socket.send(new Message(
                MessageType.AUDIO_PORT_REGISTER,
                socket.getUsername(),
                peer,
                String.valueOf(audioPort)
        ));
    }

    public void registerVideoPort(String peer, int videoPort) {
        socket.send(new Message(
                MessageType.VIDEO_PORT_REGISTER,
                socket.getUsername(),
                peer,
                String.valueOf(videoPort)
        ));
    }

    public void sendFile(String to, String fileName, String fileType, byte[] data) {
        FileMessage fm = new FileMessage(
                socket.getUsername(),
                to,
                fileName,
                fileType,
                data
        );

        socket.send(fm);
    }

    public void logout() {
        socket.disconnect();
    }
}
