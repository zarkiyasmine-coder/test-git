package org.example.client.ui;

import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.example.client.controller.LoginController;
import org.example.utils.Constants;

public class LoginView extends Application {

    @Override
    public void start(Stage primaryStage) {
        LoginController controller = new LoginController(primaryStage);

        // ---- Champs ----
        TextField usernameField = new TextField();
        usernameField.setPromptText("ex: Alice");
        usernameField.getStyleClass().add("login-field");

        TextField serverField = new TextField(Constants.SERVER_HOST);
        serverField.getStyleClass().add("login-field");

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #DC3545; -fx-font-size: 12px;");

        // ---- Bouton ----
        Button loginBtn = new Button("Se connecter →");
        loginBtn.getStyleClass().add("btn-primary");

        // ---- Action ----
        Runnable doLogin = () -> {
            String username = usernameField.getText().trim();
            String host     = serverField.getText().trim();
            if (username.isEmpty()) {
                errorLabel.setText("Veuillez entrer un nom d'utilisateur.");
                return;
            }
            try {
                // On appelle seulement le contrôleur.
                // C'est lui qui va changer le contenu de la fenêtre et faire le .show()
                controller.onLogin(username, host);

                // SUPPRIME OU COMMENTE la ligne ci-dessous :
                // primaryStage.hide();
            } catch (Exception e) {
                errorLabel.setText("Connexion impossible : " + e.getMessage());
            }
        };

        loginBtn.setOnAction(e -> doLogin.run());
        usernameField.setOnAction(e -> doLogin.run());

        // ---- Layout ----
        VBox card = new VBox(18);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(380);

        Text title    = new Text(" CHAT APP");
        title.getStyleClass().add("login-title");
        Label subtitle = new Label("Connectez-vous pour commencer à discuter");
        subtitle.getStyleClass().add("login-subtitle");

        Label lblUser   = new Label("NOM D'UTILISATEUR");
        lblUser.getStyleClass().add("login-label");
        Label lblServer = new Label("ADRESSE DU SERVEUR");
        lblServer.getStyleClass().add("login-label");

        VBox userBox   = new VBox(4, lblUser,   usernameField);
        VBox serverBox = new VBox(4, lblServer, serverField);

        card.getChildren().addAll(
                title, subtitle,
                new Separator(),
                userBox, serverBox,
                errorLabel,
                loginBtn);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(40));

        Scene scene = new Scene(root, 520, 480);
        scene.getStylesheets().add(
                getClass().getResource("/org/example/styles.css").toExternalForm());
        primaryStage.setTitle("CHAT APP Connexion");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}