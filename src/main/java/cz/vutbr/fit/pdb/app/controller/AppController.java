package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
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
import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class AppController implements Initializable {

    @FXML private Pane mapPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);
        SpatialController SDOPanelCtl = new SpatialController();
        swingNode.setContent(SDOPanelCtl.getView());
        mapPane.getChildren().add(swingNode); // Adding swing node

        Connection dbc = null;
        try {
            dbc = DBConnection.getInstance(System.getProperty("login"), System.getProperty("password"));
        } catch (SQLException e) {
            System.out.print(e.getMessage());
        }
        //TODO: drive behavior

        //try {
        //SDOPanelCtl.loadShapesFromFile("dbsource/points.csv");
        //} catch (IOException e) {
        //    e.printStackTrace();
        //}

        try {

            SDOPanelCtl.setModel(ObjectEntity.loadShapesFromDb(dbc));
            SDOPanelCtl.getView().repaint();

        } catch (NullPointerException | SQLException e) {
            System.out.print(e.getMessage());
        }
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
