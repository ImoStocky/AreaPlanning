package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controller.DBConnection;
import cz.vutbr.fit.pdb.app.controller.PersistenceManager;
import cz.vutbr.fit.pdb.app.controller.SpatialController;
import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingNode;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import javax.swing.*;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);

        Pane pane = new Pane();
        pane.getChildren().add(swingNode); // Adding swing node

        SpatialController SDOPanelCtl = new SpatialController();
        swingNode.setContent(SDOPanelCtl.getView());

        stage.setScene(new Scene(pane, 500, 500));
        stage.setOnCloseRequest(this.getCloseSystemEvent());
        stage.show();
        Connection dbc = null;
        try {
            dbc = DBConnection.getInstance(System.getProperty("login"), System.getProperty("password"));
            Entity.setConnection(dbc);
        } catch (SQLException e) {
            System.out.print(e.getMessage());
        }
            //TODO: drive behavior
        try {
            //SDOPanelCtl.setModel(new PersistenceManager().loadShapesFromFile("dbsource/points.csv"));
            SDOPanelCtl.setModel(new ObjectEntity(null).select());
            SDOPanelCtl.getView().repaint();
            //} catch (IOException e) {
            //    e.printStackTrace();
            //}
        } catch (Exception e) {
            System.out.print(e.getMessage());
        }
    }

    private void createAndSetSwingContent(final SwingNode swingNode) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                //JPanel panel = new SpatialView(500,500);
                //swingNode.setContent(panel);
            }
        });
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

