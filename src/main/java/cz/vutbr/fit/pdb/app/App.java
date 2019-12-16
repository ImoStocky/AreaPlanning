package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controller.AppController;
import cz.vutbr.fit.pdb.app.controller.DBConnection;
import cz.vutbr.fit.pdb.app.controller.LoginController;
import cz.vutbr.fit.pdb.app.controller.SpatialController;
import cz.vutbr.fit.pdb.app.view.SpatialView;


import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingNode;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import javax.swing.*;
import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;

public class App extends Application {

    private Stage primaryStage;
    private BorderPane rootLayout;

    AppController appPaneController;
    LoginController loginDialogController;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("TestApp");

        initRootLayout();
        showLoginPane();
    }

    /**
     * Initializes the root layout.
     */
    public void initRootLayout() {
        try {
            // Load root layout from fxml file.
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("/fxml/App.fxml"));
            rootLayout = (BorderPane) loader.load();
            appPaneController = loader.getController();
            Scene scene = new Scene(rootLayout);
            primaryStage.setScene(scene);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Shows the person overview inside the root layout.
     */
    public void showLoginPane() {
        try {
            // Load person overview.
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("/fxml/LoginPane.fxml"));
            GridPane loginPane = (GridPane) loader.load();

            rootLayout.setLeft(null);
            rootLayout.setRight(null);
            rootLayout.setBottom(null);
            rootLayout.setCenter(loginPane);
            primaryStage.show();

            //skip login
            loginDialogController = loader.getController();
            loginDialogController.setAppController(appPaneController);
            //loginDialogController.handleSubmitButtonAction(null);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Returns the main stage.
     *
     * @return
     */
    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }

    public EventHandler<WindowEvent> getCloseSystemEvent() {
        return new EventHandler<WindowEvent>() {
            @Override
            public void handle(WindowEvent event) {
                try {
                    DBConnection.getInstance().close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
                Platform.exit();
            }
        };
    }
}


