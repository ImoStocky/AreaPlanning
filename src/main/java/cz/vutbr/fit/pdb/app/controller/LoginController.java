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

import java.sql.Connection;

public class LoginController {

    private AppController appPaneController;
    private boolean isLoggedIn = false;
    private Connection connection;

    @FXML private Text actiontarget;

    @FXML private TextField loginField;

    @FXML private PasswordField passwordField;

    @FXML private TextField serviceNameField;

    @FXML private TextField hostField;

    @FXML private TextField portField;

    @FXML private CheckBox initCheckbox;

    @FXML void initialize() {
        initCheckbox.setSelected(false);
    }

    @FXML public void handleSubmitButtonAction(ActionEvent event) {
        //For test purpose only
        if (loginField.getText().isEmpty()) {
            loginField.setText(System.getProperty("login"));
            passwordField.setText(System.getProperty("password"));
        }

        actiontarget.setText("");
        if(loginField.getText().trim().isEmpty() || passwordField.getText().trim().isEmpty()) {
            actiontarget.setText("Please specify login and password!");
            return;
        }

        try {
            Connection conn = DBConnection.setConnection(
                loginField.getText(),
                passwordField.getText(),
                serviceNameField.getText().trim().isEmpty() ? serviceNameField.getPromptText() : serviceNameField.getText(),
                hostField.getText().trim().isEmpty() ? hostField.getPromptText() : hostField.getText(),
                portField.getText().trim().isEmpty() ? portField.getPromptText() : portField.getText()
                );

            if (initCheckbox.isSelected()){
                try {
                    appPaneController.initModel(conn);

                } catch (AppController.InitException ie) {
                    actiontarget.setText(ie.getMessage());
                    return;
                }
            } else {
            }

            appPaneController.initialize(); //same as one after FXML is run
            appPaneController.setConnection(conn);
        }

        catch (Exception e) {
            actiontarget.setText(e.getMessage());
        }
    }

    public void setAppController(AppController appPaneController) {
        this.appPaneController = appPaneController;
    }
}
