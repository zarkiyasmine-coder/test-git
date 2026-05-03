package org.example.client.ui;

import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.Duration;
import org.example.client.controller.CallController;
import org.example.model.CallRequest;

public class CallView {

    private Stage                stage;
    private CallController       controller;
    private String               peer;
    private CallRequest.CallType callType;
    private boolean              isIncoming;

    private Label     statusLabel;
    private ImageView videoView      = new ImageView(); // vidéo distante (grande)
    private ImageView localVideoView = new ImageView(); // votre caméra (petite)
    private boolean   muted          = false;
    private Runnable  onMuteToggle;

    public CallView(String peer, CallRequest.CallType type,
                    CallController controller, boolean isIncoming) {
        this.peer       = peer;
        this.callType   = type;
        this.controller = controller;
        this.isIncoming = isIncoming;
    }

    public void setOnMuteToggle(Runnable callback) {
        this.onMuteToggle = callback;
    }

    public void show() {
        stage = new Stage();
        stage.setTitle((callType == CallRequest.CallType.VIDEO
                ? "📹" : "🎤") + " Appel avec " + peer);
        stage.initModality(Modality.NONE);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);

        VBox root = new VBox(24);
        root.getStyleClass().add("call-root");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(32));

        // Avatar animé
        StackPane avatarRing  = new StackPane();
        avatarRing.getStyleClass().add("call-avatar-ring");
        StackPane avatarInner = new StackPane();
        avatarInner.getStyleClass().add("call-avatar-inner");
        Label initial = new Label(peer.substring(0, 1).toUpperCase());
        initial.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatarInner.getChildren().add(initial);
        avatarRing.getChildren().add(avatarInner);

        ScaleTransition pulse = new ScaleTransition(Duration.millis(900), avatarRing);
        pulse.setFromX(1.0); pulse.setToX(1.08);
        pulse.setFromY(1.0); pulse.setToY(1.08);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();

        Label peerName = new Label(peer);
        peerName.getStyleClass().add("call-peer-name");
        statusLabel = new Label(isIncoming ? "Appel entrant..." : "Appel en cours...");
        statusLabel.getStyleClass().add("call-status-label");

        root.getChildren().addAll(avatarRing, peerName, statusLabel);

        // Zone vidéo
        if (callType == CallRequest.CallType.VIDEO) {
            // Grande vue : l'autre personne
            videoView.setFitWidth(320);
            videoView.setFitHeight(240);
            videoView.setPreserveRatio(true);
            videoView.setStyle("-fx-background-color: #0D0D1A;");

            // Petite vue : vous-même (coin bas-droit)
            localVideoView.setFitWidth(100);
            localVideoView.setFitHeight(75);
            localVideoView.setPreserveRatio(true);
            localVideoView.setStyle(
                    "-fx-background-color: #1a1a2e;" +
                            "-fx-border-color: #00d4aa;" +
                            "-fx-border-width: 2;");

            StackPane videoStack = new StackPane();
            StackPane.setAlignment(localVideoView, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(localVideoView, new Insets(0, 8, 8, 0));
            videoStack.getChildren().addAll(videoView, localVideoView);
            videoStack.setStyle("-fx-background-color: #0D0D1A;");
            videoStack.setPrefSize(320, 240);

            VBox videoBox = new VBox(videoStack);
            videoBox.setAlignment(Pos.CENTER);
            videoBox.setPadding(new Insets(8));
            root.getChildren().add(videoBox);
        }

        // Boutons
        Button muteBtn = new Button("🎤");
        muteBtn.getStyleClass().add("btn-mute");
        muteBtn.setTooltip(new Tooltip("Muet"));
        muteBtn.setOnAction(e -> {
            muted = !muted;
            muteBtn.setText(muted ? "🔇" : "🎤");
            muteBtn.getTooltip().setText(muted ? "Activer le micro" : "Muet");
            if (onMuteToggle != null) onMuteToggle.run();
        });

        Button endBtn = new Button("📵");
        endBtn.getStyleClass().add("btn-end-call");
        endBtn.setTooltip(new Tooltip("Terminer l'appel"));
        endBtn.setOnAction(e -> {
            controller.endCall();
            stage.close();
        });

        HBox controls = new HBox(20, muteBtn, endBtn);
        controls.setAlignment(Pos.CENTER);
        root.getChildren().add(controls);

        Scene scene = new Scene(root,
                callType == CallRequest.CallType.VIDEO ? 400 : 300,
                callType == CallRequest.CallType.VIDEO ? 600 : 380);
        scene.getStylesheets().add(
                getClass().getResource("/org/example/styles.css").toExternalForm());

        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.endCall());
        stage.show();
    }

    public void setStatus(String text) {
        if (statusLabel != null)
            javafx.application.Platform.runLater(() -> statusLabel.setText(text));
    }

    public ImageView getVideoView()      { return videoView; }
    public ImageView getLocalVideoView() { return localVideoView; }

    public void close() {
        if (stage != null)
            javafx.application.Platform.runLater(() -> stage.close());
    }
}