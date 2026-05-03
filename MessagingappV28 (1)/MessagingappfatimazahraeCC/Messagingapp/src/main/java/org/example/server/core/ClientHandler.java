package org.example.server.core;

import org.example.model.CallRequest;
import org.example.protocol.*;
import org.example.server.database.dao.CallDAO;
import org.example.server.database.dao.ContactDAO;
import org.example.server.database.dao.MessageDAO;
import org.example.server.database.dao.UserDAO;
import org.example.server.database.entity.DbCall;
import org.example.server.database.entity.DbContact;
import org.example.server.database.entity.DbMessage;
import org.example.server.database.entity.DbUser;
import org.example.server.network.MediaRelay;
import org.example.server.service.*;

import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ClientHandler implements Runnable {

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String username;

    private Map<String, ClientHandler> clients;
    private GroupManager groupManager;
    private MediaRelay audioRelay;
    private MediaRelay videoRelay;

    private AuthService authService;
    private ChatService chatService;
    private CallService callService;
    private GroupService groupService;

    private UserDAO userDAO = new UserDAO();
    private ContactDAO contactDAO = new ContactDAO();
    private MessageDAO messageDAO = new MessageDAO();
    private CallDAO callDAO = new CallDAO();

    public ClientHandler(Socket socket,
                         Map<String, ClientHandler> clients,
                         GroupManager groupManager,
                         MediaRelay audioRelay,
                         MediaRelay videoRelay) {
        this.socket = socket;
        this.clients = clients;
        this.groupManager = groupManager;
        this.audioRelay = audioRelay;
        this.videoRelay = videoRelay;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            authService = new AuthService(clients, this);
            chatService = new ChatService(clients);
            callService = new CallService(clients, audioRelay, videoRelay);
            groupService = new GroupService(clients, groupManager);

            Object first = in.readObject();

            if (first instanceof Message) {
                Message loginMsg = (Message) first;

                if (loginMsg.getType() == MessageType.LOGIN) {
                    this.username = authService.login(loginMsg.getSender());

                    System.out.println("[LOGIN] Utilisateur reçu : " + this.username);

                    if (this.username != null) {
                        userDAO.create(new DbUser(this.username, "online"));
                        userDAO.updateStatus(this.username, "online");

                        System.out.println("[Database] Utilisateur connecté : " + this.username);

                        // Charger tout de suite les anciens contacts depuis la base.
                        // Comme ça, après un redémarrage du serveur, l'utilisateur retrouve
                        // les contacts avec qui il a déjà parlé, même s'ils sont hors ligne.
                        sendContactsHistory();
                    }
                }
            }

            Object obj;

            while ((obj = in.readObject()) != null) {

                if (obj instanceof FileMessage) {
                    chatService.forwardFile((FileMessage) obj, clients);

                } else if (obj instanceof CallRequest) {
                    callService.handleCallRequest((CallRequest) obj);

                } else if (obj instanceof Message) {
                    route((Message) obj);
                }
            }

        } catch (EOFException | SocketException e) {
            System.out.println((username != null ? username : "?") + " déconnecté.");

        } catch (Exception e) {
            e.printStackTrace();

        } finally {
            disconnect();
        }
    }

    private void route(Message msg) {
        switch (msg.getType()) {

            case TEXT:
                chatService.sendPrivate(msg);
                break;

            case LOAD_CONTACTS:
                sendContactsHistory();
                break;

            case LOAD_HISTORY:
                sendMessagesHistory(msg.getReceiver());
                break;

            case LOAD_CALL_HISTORY:
                sendCallsHistory(msg.getReceiver());
                break;

            case CALL_ACCEPT:
            case CALL_REJECT:
            case CALL_END:
            case AUDIO_PORT_REGISTER:
            case VIDEO_PORT_REGISTER:
                callService.handleCallSignal(msg);
                break;

            case GROUP_CREATE:
            case GROUP_ADD_MEMBER:
            case GROUP_REMOVE_MEMBER:
            case GROUP_MESSAGE:
                groupService.handle(msg);
                break;

            case LOGOUT:
                disconnect();
                break;

            default:
                break;
        }
    }

    private void sendContactsHistory() {
        if (username == null) return;

        List<DbContact> contacts = contactDAO.findContactsOf(username);

        String content = contacts.stream()
                .map(DbContact::getContactUsername)
                .filter(u -> u != null && !u.isBlank() && !u.equals(username))
                .distinct()
                .collect(Collectors.joining("\n"));

        sendObject(new Message(
                MessageType.CONTACTS_RESPONSE,
                "SERVER",
                username,
                content
        ));
    }

    private void sendMessagesHistory(String peer) {
        if (username == null || peer == null || peer.isBlank()) return;

        List<DbMessage> messages = messageDAO.findConversation(username, peer);
        StringBuilder content = new StringBuilder();

        for (DbMessage m : messages) {
            content.append(nullToEmpty(m.getSender())).append('\t')
                    .append(nullToEmpty(m.getReceiver())).append('\t')
                    .append(nullToEmpty(m.getSentAt())).append('\t')
                    .append(encode(m.getContent()))
                    .append('\n');
        }

        sendObject(new Message(
                MessageType.HISTORY_RESPONSE,
                "SERVER",
                peer,
                content.toString()
        ));
    }

    private void sendCallsHistory(String peer) {
        if (username == null || peer == null || peer.isBlank()) return;

        List<DbCall> calls = callDAO.findCallsBetween(username, peer);
        StringBuilder content = new StringBuilder();

        for (DbCall c : calls) {
            content.append(peer).append('\t')
                    .append(nullToEmpty(c.getCaller())).append('\t')
                    .append(nullToEmpty(c.getCallee())).append('\t')
                    .append(nullToEmpty(c.getCallType())).append('\t')
                    .append(nullToEmpty(c.getCallStatus())).append('\t')
                    .append(nullToEmpty(c.getStartedAt())).append('\t')
                    .append(c.getDurationSeconds())
                    .append('\n');
        }

        sendObject(new Message(
                MessageType.CALL_HISTORY_RESPONSE,
                "SERVER",
                peer,
                content.toString()
        ));
    }

    private String encode(String text) {
        if (text == null) text = "";
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public synchronized void sendObject(Object obj) {
        try {
            out.writeObject(obj);
            out.flush();
            out.reset();

        } catch (IOException e) {
            System.err.println("Erreur envoi vers " + username + " : " + e.getMessage());
        }
    }

    private void disconnect() {
        if (username != null) {
            String oldUsername = username;

            try {
                userDAO.updateStatus(oldUsername, "offline");
                System.out.println("[Database] Utilisateur déconnecté : " + oldUsername);
            } catch (Exception e) {
                System.out.println("[Database] Erreur déconnexion : " + e.getMessage());
            }

            clients.remove(oldUsername);
            new AuthService(clients, this).broadcastUserList();

            username = null;
        }

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }

    public InetAddress getClientAddress() {
        return socket.getInetAddress();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String u) {
        this.username = u;
    }
}
