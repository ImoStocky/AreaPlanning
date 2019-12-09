package cz.vutbr.fit.pdb.app.controller;
import cz.vutbr.fit.pdb.app.App;
import cz.vutbr.fit.pdb.app.model.Entity;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.awt.*;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

public class LoginController {

    private boolean isLoggedIn = false;
    private Connection connection;

    @FXML private Text actiontarget;

    @FXML private TextField loginField;

    @FXML private PasswordField passwordField;

    @FXML private TextField serviceNameField;

    @FXML private TextField hostField;

    @FXML private TextField portField;

    @FXML private CheckBox initCheckbox;

    @FXML protected void handleSubmitButtonAction(ActionEvent event) {
        //For test purpose only
        loginField.setText(System.getProperty("login"));
        passwordField.setText(System.getProperty("password"));

        actiontarget.setText("");
        if(loginField.getText().trim().isEmpty() || passwordField.getText().trim().isEmpty()) {
            actiontarget.setText("Please specify login and password!");
            return;
        }
        Node node = (Node) event.getSource();
        final Stage stage = (Stage) node.getScene().getWindow();
        try {
            Connection conn = DBConnection.setConnection(
                loginField.getText(),
                passwordField.getText(),
                serviceNameField.getText().trim().isEmpty() ? serviceNameField.getPromptText() : serviceNameField.getText(),
                hostField.getText().trim().isEmpty() ? hostField.getPromptText() : hostField.getText(),
                portField.getText().trim().isEmpty() ? portField.getPromptText() : portField.getText()
                );

            Entity.setConnection(conn);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/App.fxml"));
            Parent root = loader.load();
            AppController appController = loader.getController();
            appController.initAppPane();
            appController.inializeSpatialPane(conn,initCheckbox.isSelected());

            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
            stage.centerOnScreen();

        }
        catch (Exception e) {
            actiontarget.setText(e.getMessage());
        }
    }
}
