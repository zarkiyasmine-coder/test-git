package org.example.client.ui;

import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import org.example.client.controller.ChatController;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Base64;
import javafx.stage.FileChooser;

public class ChatView {

    private ChatController controller;
    private Stage          stage;

    // Contacts
    private ListView<String>              contactList  = new ListView<>();
    private String                        selectedUser = null;
    private Set<String>                   savedContacts = new TreeSet<>();
    private Set<String>                   onlineUsers   = new TreeSet<>();

    // Messages
    private Map<String, VBox>             chatPanes    = new HashMap<>();
    private Map<String, List<HistoryMessage>> messageHistories = new HashMap<>();
    private Map<String, List<HistoryCall>>    callHistories    = new HashMap<>();
    private ScrollPane                    scrollPane   = new ScrollPane();

    // Header
    private Label                         headerName   = new Label("Sélectionnez un contact");
    private Label                         headerStatus = new Label("Contact");

    // Saisie
    private TextField                     inputField   = new TextField();

    public ChatView(ChatController controller, Stage stage) {
        this.controller = controller;
        this.stage      = stage;
    }

    public void show() {
        stage.setTitle("WhatsApp Clone — " + controller.getUsername());

        BorderPane root = new BorderPane();

        // ---- GAUCHE : Sidebar contacts ----
        VBox sidebar = buildSidebar();
        root.setLeft(sidebar);

        // ---- CENTRE : Zone de chat ----
        BorderPane chatPane = buildChatPanel();
        root.setCenter(chatPane);

        Scene scene = new Scene(root, 980, 660);
        scene.getStylesheets().add(
                getClass().getResource("/org/example/styles.css").toExternalForm());

        stage.setScene(scene);
        stage.setMinWidth(750);
        stage.setMinHeight(500);
        stage.show();
    }

    // ================================================================== //
    //  Construction UI
    // ================================================================== //

    private VBox buildSidebar() {
        HBox sideHeader = new HBox(10);
        sideHeader.getStyleClass().add("sidebar-header");
        sideHeader.setAlignment(Pos.CENTER_LEFT);
        sideHeader.setPadding(new Insets(14, 16, 14, 16));

        Label title = new Label("💬 Contacts");
        title.getStyleClass().add("sidebar-title");
        HBox.setHgrow(title, Priority.ALWAYS);
        sideHeader.getChildren().add(title);

        contactList.getStyleClass().add("contact-list");
        contactList.setCellFactory(lv -> new ContactCell());
        contactList.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, val) -> selectUser(val));
        VBox.setVgrow(contactList, Priority.ALWAYS);

        VBox sidebar = new VBox(sideHeader, contactList);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(280);
        return sidebar;
    }

    private BorderPane buildChatPanel() {
        BorderPane panel = new BorderPane();

        HBox header = new HBox(12);
        header.getStyleClass().add("chat-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 16, 10, 16));

        Circle avatar = new Circle(20, Color.web("#DFE5E7"));
        VBox nameBox = new VBox(2);
        headerName.getStyleClass().add("chat-header-name");
        headerStatus.getStyleClass().add("chat-header-status");
        nameBox.getChildren().addAll(headerName, headerStatus);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        Button audioBtn = new Button("🎤");
        audioBtn.getStyleClass().add("btn-audio-call");
        audioBtn.setTooltip(new Tooltip("Appel audio"));
        audioBtn.setOnAction(e -> controller.startAudioCall(selectedUser));

        Button videoBtn = new Button("📹");
        videoBtn.getStyleClass().add("btn-video-call");
        videoBtn.setTooltip(new Tooltip("Appel vidéo"));
        videoBtn.setOnAction(e -> controller.startVideoCall(selectedUser));

        header.getChildren().addAll(avatar, nameBox, audioBtn, videoBtn);
        panel.setTop(header);

        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.getStyleClass().add("chat-area");
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        panel.setCenter(scrollPane);

        Label placeholder = new Label("Sélectionnez un contact pour démarrer");
        placeholder.setStyle("-fx-text-fill: #667781; -fx-font-size: 14px;");
        StackPane empty = new StackPane(placeholder);
        empty.getStyleClass().add("chat-area");
        empty.setPrefHeight(400);
        scrollPane.setContent(empty);

        HBox inputBar = buildInputBar();
        panel.setBottom(inputBar);

        return panel;
    }

    private HBox buildInputBar() {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("input-bar");
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(8, 16, 8, 16));

        Button fileBtn = new Button("📎");
        fileBtn.getStyleClass().add("btn-send");
        fileBtn.setTooltip(new Tooltip("Envoyer un fichier"));
        fileBtn.setOnAction(e -> pickAndSendFile());

        inputField.setPromptText("Écrivez un message...");
        inputField.getStyleClass().add("message-input");
        inputField.setOnAction(e -> sendMessage());
        HBox.setHgrow(inputField, Priority.ALWAYS);

        Button sendBtn = new Button("➤");
        sendBtn.getStyleClass().add("btn-send");
        sendBtn.setOnAction(e -> sendMessage());

        bar.getChildren().addAll(fileBtn, inputField, sendBtn);
        return bar;
    }

    private void pickAndSendFile() {
        if (selectedUser == null) { showInfo("Sélectionnez un contact."); return; }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir un fichier");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png","*.jpg","*.jpeg","*.gif"),
                new FileChooser.ExtensionFilter("PDF",    "*.pdf"),
                new FileChooser.ExtensionFilter("Vidéo",  "*.mp4","*.avi"),
                new FileChooser.ExtensionFilter("Tous",   "*.*")
        );

        File file = chooser.showOpenDialog(stage);
        if (file == null) return;

        new Thread(() -> {
            try {
                byte[] data = java.nio.file.Files.readAllBytes(file.toPath());
                String name = file.getName();
                String type = detectType(name);

                controller.sendFile(selectedUser, name, type, data);

                Platform.runLater(() ->
                        appendFile(controller.getUsername(), name, type, data, true));

            } catch (IOException ex) {
                Platform.runLater(() -> showInfo("Erreur lecture fichier : " + ex.getMessage()));
            }
        }, "file-sender").start();
    }

    private String detectType(String name) {
        String lower = name.toLowerCase();
        if (lower.matches(".*\\.(png|jpg|jpeg|gif|bmp|webp)")) return "image";
        if (lower.endsWith(".pdf"))                             return "pdf";
        if (lower.matches(".*\\.(mp4|avi|mkv|mov)"))           return "video";
        return "file";
    }

    // ================================================================== //
    //  Logique
    // ================================================================== //

    private void selectUser(String user) {
        if (user == null) return;
        selectedUser = user;
        headerName.setText(user);
        headerStatus.setText(onlineUsers.contains(user) ? "En ligne" : "Hors ligne / historique");

        VBox pane = getOrCreatePane(user);
        scrollPane.setContent(pane);
        controller.loadHistory(user);
        Platform.runLater(() -> scrollPane.setVvalue(1.0));
    }

    private void sendMessage() {
        if (selectedUser == null) {
            showInfo("Sélectionnez un contact.");
            return;
        }
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        controller.sendMessage(selectedUser, text);
        appendMessage(controller.getUsername(), text, true);
        inputField.clear();
    }

    // ================================================================== //
    //  API publique
    // ================================================================== //

    public void addContact(String username) {
        if (username == null || username.isBlank() || username.equals(controller.getUsername())) return;
        savedContacts.add(username);
        refreshContactList();
    }

    public void updateSavedContacts(String contactsText) {
        savedContacts.clear();
        if (contactsText != null && !contactsText.isBlank()) {
            for (String line : contactsText.split("\\R")) {
                String contact = line.trim();
                if (!contact.isEmpty() && !contact.equals(controller.getUsername())) {
                    savedContacts.add(contact);
                }
            }
        }
        refreshContactList();
    }

    /** Met à jour la liste des utilisateurs connectés (CSV), sans supprimer les contacts sauvegardés. */
    public void updateUserList(String csv) {
        onlineUsers.clear();
        if (csv != null && !csv.isBlank()) {
            for (String u : csv.split(",")) {
                String user = u.trim();
                if (!user.isEmpty() && !user.equals(controller.getUsername())) {
                    onlineUsers.add(user);
                }
            }
        }
        refreshContactList();
        if (selectedUser != null) {
            headerStatus.setText(onlineUsers.contains(selectedUser) ? "En ligne" : "Hors ligne / historique");
        }
    }

    private void refreshContactList() {
        Platform.runLater(() -> {
            String oldSelection = contactList.getSelectionModel().getSelectedItem();

            TreeSet<String> allContacts = new TreeSet<>();
            allContacts.addAll(savedContacts);
            allContacts.addAll(onlineUsers);

            contactList.getItems().setAll(allContacts);

            String toSelect = oldSelection != null ? oldSelection : selectedUser;
            if (toSelect != null && allContacts.contains(toSelect)) {
                contactList.getSelectionModel().select(toSelect);
            }
        });
    }

    public void setConversationHistory(String peer, String content) {
        if (peer == null || peer.isBlank()) return;
        messageHistories.put(peer, parseMessages(content));
        rebuildHistoryPane(peer);
    }

    public void setCallHistory(String peer, String content) {
        if (peer == null || peer.isBlank()) return;
        callHistories.put(peer, parseCalls(content));
        rebuildHistoryPane(peer);
    }

    /** Ajoute un message dans le panneau du peer correspondant. */
    public void appendMessage(String peer, String text, boolean fromMe) {
        String paneKey = fromMe ? selectedUser : peer;
        if (paneKey == null) return;

        VBox pane = getOrCreatePane(paneKey);
        Node bubble = buildBubble(fromMe ? "Moi" : peer, text, fromMe);

        Platform.runLater(() -> {
            pane.getChildren().add(bubble);
            if (paneKey.equals(selectedUser)) {
                scrollPane.setContent(pane);
                scrollPane.setVvalue(1.0);
            }
        });
    }

    public void appendFile(String peer, String fileName,
                           String fileType, byte[] data, boolean fromMe) {
        String paneKey = fromMe ? selectedUser : peer;
        if (paneKey == null) return;

        VBox pane = getOrCreatePane(paneKey);
        Node bubble = buildFileBubble(fileName, fileType, data, fromMe);

        Platform.runLater(() -> {
            pane.getChildren().add(bubble);
            if (paneKey.equals(selectedUser)) {
                scrollPane.setContent(pane);
                scrollPane.setVvalue(1.0);
            }
        });
    }

    public void setHeaderStatus(String text) {
        Platform.runLater(() -> headerStatus.setText(text));
    }

    // ================================================================== //
    //  Historique messages/appels
    // ================================================================== //

    private VBox getOrCreatePane(String user) {
        return chatPanes.computeIfAbsent(user, k -> {
            VBox v = new VBox(8);
            v.getStyleClass().add("message-list");
            v.setPadding(new Insets(12));
            return v;
        });
    }

    private void rebuildHistoryPane(String peer) {
        VBox pane = getOrCreatePane(peer);
        List<HistoryEntry> entries = new ArrayList<>();

        for (HistoryMessage m : messageHistories.getOrDefault(peer, Collections.emptyList())) {
            boolean fromMe = controller.getUsername().equals(m.sender);
            entries.add(new HistoryEntry(m.time, buildBubble(fromMe ? "Moi" : m.sender, m.text, fromMe, shortTime(m.time))));
        }

        for (HistoryCall c : callHistories.getOrDefault(peer, Collections.emptyList())) {
            boolean fromMe = controller.getUsername().equals(c.caller);
            entries.add(new HistoryEntry(c.startedAt, buildCallBubble(c, fromMe)));
        }

        entries.sort(Comparator.comparing(e -> e.time == null ? "" : e.time));

        Platform.runLater(() -> {
            pane.getChildren().clear();
            for (HistoryEntry entry : entries) {
                pane.getChildren().add(entry.node);
            }
            if (peer.equals(selectedUser)) {
                scrollPane.setContent(pane);
                scrollPane.setVvalue(1.0);
            }
        });
    }

    private List<HistoryMessage> parseMessages(String content) {
        List<HistoryMessage> result = new ArrayList<>();
        if (content == null || content.isBlank()) return result;

        for (String line : content.split("\\R")) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\t", -1);
            if (parts.length < 4) continue;

            String sender = parts[0];
            String receiver = parts[1];
            String time = parts[2];
            String text = decode(parts[3]);
            result.add(new HistoryMessage(sender, receiver, time, text));
        }
        return result;
    }

    private List<HistoryCall> parseCalls(String content) {
        List<HistoryCall> result = new ArrayList<>();
        if (content == null || content.isBlank()) return result;

        for (String line : content.split("\\R")) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\t", -1);
            if (parts.length < 7) continue;

            int duration = 0;
            try { duration = Integer.parseInt(parts[6]); } catch (Exception ignored) {}

            result.add(new HistoryCall(
                    parts[0], // peer
                    parts[1], // caller
                    parts[2], // callee
                    parts[3], // type
                    parts[4], // status
                    parts[5], // startedAt
                    duration
            ));
        }
        return result;
    }

    private String decode(String encoded) {
        try {
            byte[] data = Base64.getDecoder().decode(encoded);
            return new String(data, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private String shortTime(String dbTime) {
        if (dbTime == null || dbTime.isBlank()) {
            return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        }
        if (dbTime.length() >= 16) return dbTime.substring(11, 16);
        return dbTime;
    }

    // ================================================================== //
    //  Construction des bulles
    // ================================================================== //

    private Node buildBubble(String sender, String text, boolean fromMe) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        return buildBubble(sender, text, fromMe, time);
    }

    private Node buildBubble(String sender, String text, boolean fromMe, String time) {
        Label msgLabel  = new Label(text);
        msgLabel.getStyleClass().add("bubble-text");
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(340);

        Label timeLabel = new Label(time);
        timeLabel.getStyleClass().add("bubble-time");

        HBox timeRow = new HBox(timeLabel);
        timeRow.setAlignment(fromMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        VBox bubble = new VBox(4, msgLabel, timeRow);
        bubble.getStyleClass().add(fromMe ? "bubble-out" : "bubble-in");
        bubble.setMaxWidth(360);

        HBox row = new HBox(bubble);
        row.setPadding(new Insets(2, 0, 2, 0));
        row.setAlignment(fromMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private Node buildCallBubble(HistoryCall call, boolean fromMe) {
        String status = switch (call.status == null ? "" : call.status) {
            case "ACCEPTED" -> "accepté";
            case "ENDED" -> "terminé";
            case "REJECTED" -> "refusé";
            case "MISSED" -> "manqué";
            case "PENDING" -> "en attente";
            default -> call.status == null ? "" : call.status.toLowerCase();
        };

        String durationText = call.durationSeconds > 0
                ? " • " + call.durationSeconds + " sec"
                : "";

        String text = "📞 Appel " + safeLower(call.type) + " " + status + durationText;
        return buildBubble(fromMe ? "Moi" : call.caller, text, fromMe, shortTime(call.startedAt));
    }

    private String safeLower(String value) {
        return value == null ? "" : value.toLowerCase();
    }

    private Node buildFileBubble(String fileName, String fileType,
                                 byte[] data, boolean fromMe) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

        VBox content = new VBox(6);

        if ("image".equals(fileType) && data != null) {
            javafx.scene.image.Image img = new javafx.scene.image.Image(
                    new java.io.ByteArrayInputStream(data));
            javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(img);
            iv.setFitWidth(220);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            content.getChildren().add(iv);
        } else {
            String icon = "pdf".equals(fileType) ? "📄"
                    : "video".equals(fileType) ? "🎬" : "📎";
            Label iconLabel = new Label(icon + " " + fileName);
            iconLabel.getStyleClass().add("bubble-text");
            content.getChildren().add(iconLabel);
        }

        Button saveBtn = new Button("⬇ Enregistrer");
        saveBtn.setStyle("-fx-font-size: 11px; -fx-cursor: hand;");
        saveBtn.setOnAction(e -> saveFile(fileName, data));
        content.getChildren().add(saveBtn);

        Label timeLabel = new Label(time);
        timeLabel.getStyleClass().add("bubble-time");
        content.getChildren().add(timeLabel);

        VBox bubble = new VBox(content);
        bubble.getStyleClass().add(fromMe ? "bubble-out" : "bubble-in");
        bubble.setMaxWidth(260);

        HBox row = new HBox(bubble);
        row.setPadding(new Insets(2, 0, 2, 0));
        row.setAlignment(fromMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private void saveFile(String fileName, byte[] data) {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName(fileName);
        File dest = chooser.showSaveDialog(stage);
        if (dest == null) return;
        try {
            java.nio.file.Files.write(dest.toPath(), data);
            showInfo("Fichier enregistré !");
        } catch (IOException ex) {
            showInfo("Erreur : " + ex.getMessage());
        }
    }

    // ================================================================== //
    //  Utilitaires
    // ================================================================== //

    private void showInfo(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private static class HistoryEntry {
        String time;
        Node node;
        HistoryEntry(String time, Node node) {
            this.time = time;
            this.node = node;
        }
    }

    private static class HistoryMessage {
        String sender;
        String receiver;
        String time;
        String text;
        HistoryMessage(String sender, String receiver, String time, String text) {
            this.sender = sender;
            this.receiver = receiver;
            this.time = time;
            this.text = text;
        }
    }

    private static class HistoryCall {
        String peer;
        String caller;
        String callee;
        String type;
        String status;
        String startedAt;
        int durationSeconds;
        HistoryCall(String peer, String caller, String callee, String type,
                    String status, String startedAt, int durationSeconds) {
            this.peer = peer;
            this.caller = caller;
            this.callee = callee;
            this.type = type;
            this.status = status;
            this.startedAt = startedAt;
            this.durationSeconds = durationSeconds;
        }
    }

    // ---- Cell renderer contacts ----
    static class ContactCell extends ListCell<String> {
        @Override
        protected void updateItem(String user, boolean empty) {
            super.updateItem(user, empty);
            if (empty || user == null) {
                setGraphic(null);
                return;
            }
            String initial = user.substring(0, 1).toUpperCase();
            Label  avatar  = new Label(initial);
            avatar.setStyle(
                    "-fx-background-color: #25D366;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-weight: bold;" +
                            "-fx-font-size: 16px;" +
                            "-fx-min-width: 44px; -fx-min-height: 44px;" +
                            "-fx-max-width: 44px; -fx-max-height: 44px;" +
                            "-fx-background-radius: 50%;" +
                            "-fx-alignment: center;");

            Label nameLabel = new Label(user);
            nameLabel.getStyleClass().add("contact-name");
            Label statusLabel = new Label("Contact / historique");
            statusLabel.getStyleClass().add("contact-status");

            VBox  info    = new VBox(2, nameLabel, statusLabel);
            HBox  content = new HBox(12, avatar, info);
            content.setAlignment(Pos.CENTER_LEFT);
            content.setPadding(new Insets(8, 12, 8, 12));

            getStyleClass().add("contact-cell");
            setGraphic(content);
        }
    }
}
