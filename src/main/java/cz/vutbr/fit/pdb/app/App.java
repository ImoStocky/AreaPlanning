package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.view.SpatialView;


import javafx.application.Application;
import javafx.embed.swing.SwingNode;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javax.swing.*;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);

        Pane pane = new Pane();
        pane.getChildren().add(swingNode); // Adding swing node

        stage.setScene(new Scene(pane, 500, 500));
        stage.show();
    }

    private void createAndSetSwingContent(final SwingNode swingNode) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JPanel panel = new SpatialView();
                swingNode.setContent(panel);
            }
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}

