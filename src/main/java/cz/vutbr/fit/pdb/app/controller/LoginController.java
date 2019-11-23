package cz.vutbr.fit.pdb.app.controller;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.awt.*;
import java.sql.Connection;

public class LoginController {

    private boolean isLoggedIn = false;
    private Connection connection;

    @FXML private Text actiontarget;

    @FXML private TextField loginField;

    @FXML private PasswordField passwordField;

    @FXML private TextField serviceNameField;

    @FXML private TextField hostField;

    @FXML private TextField portField;

    @FXML protected void handleSubmitButtonAction(ActionEvent event) {
        try(Connection conn = DBConnection.getInstance(
                loginField.getText(),
                passwordField.getText(),
                serviceNameField.getText(),
                hostField.getText(),
                portField.getText())){
            this.connection = conn;
            this.isLoggedIn = true;

            Node node = (Node) event.getSource();
            final Stage stage = (Stage) node.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/App.fxml"));
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
            stage.centerOnScreen();

        } catch (Exception e) {
            actiontarget.setText(e.getMessage());
        }
    }




}
