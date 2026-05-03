package org.example.client.ui;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Placeholder Version 2 — Gestion des groupes.
 */
public class GroupView {

    private Stage stage;

    public GroupView() {
        stage = new Stage();
        stage.setTitle("Groupes");
        Label lbl = new Label("Groupes — Version 2");
        StackPane root = new StackPane(lbl);
        root.setAlignment(Pos.CENTER);
        stage.setScene(new Scene(root, 400, 300));
    }

    public void show() { stage.show(); }
}