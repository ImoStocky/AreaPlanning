package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.net.URL;
import java.util.ResourceBundle;

public class AppController implements Initializable {

    @FXML private Pane mapPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);

        mapPane.getChildren().add(swingNode); // Adding swing node

    }

    private void createAndSetSwingContent(final SwingNode swingNode) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JPanel panel = new SpatialView(500,500);
                swingNode.setContent(panel);
            }
        });
    }


}
