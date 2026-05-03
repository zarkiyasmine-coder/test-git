package org.example.server.service;

import org.example.protocol.*;
import org.example.server.core.ClientHandler;
import org.example.server.database.dao.FileDAO;
import org.example.server.database.dao.MessageDAO;
import org.example.server.database.entity.DbFile;
import org.example.server.database.entity.DbMessage;

import java.util.Map;

public class ChatService {

    private Map<String, ClientHandler> clients;
    private MessageDAO messageDAO = new MessageDAO();
    private FileDAO fileDAO = new FileDAO();

    public ChatService(Map<String, ClientHandler> clients) {
        this.clients = clients;
    }

    public void sendPrivate(Message msg) {

        messageDAO.create(new DbMessage(
                msg.getSender(),
                msg.getReceiver(),
                msg.getContent()
        ));

        ClientHandler target = clients.get(msg.getReceiver());
        if (target != null) {
            target.sendObject(msg);
            System.out.println("[CHAT] " + msg.getSender()
                    + " -> " + msg.getReceiver() + " : " + msg.getContent());
        } else {
            System.out.println("[CHAT] Destinataire introuvable : " + msg.getReceiver());
        }

    }

    public void forwardFile(FileMessage fm, Map<String, ClientHandler> clients) {
        fileDAO.create(new DbFile(
                fm.getSender(),
                fm.getReceiver(),
                fm.getFileName(),
                fm.getFileType(),
                fm.getFileSize(),
                fm.getData()
        ));

        ClientHandler target = clients.get(fm.getReceiver());
        if (target != null) {
            target.sendObject(fm);
            System.out.println("[FILE] " + fm.getSender()
                    + " -> " + fm.getReceiver() + " : " + fm.getFileName());
        }
    }
}
