package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controller.DBConnection;
import cz.vutbr.fit.pdb.app.controller.SpatialController;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;

import javafx.application.Application;
import javafx.embed.swing.SwingNode;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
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
        stage.show();
        Connection dbc = null;
        try {////jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb
            dbc = DBConnection.setConnection(System.getProperty("login"), System.getProperty("password"),"orclpdb", "gort.fit.vutbr.cz", "1521");
        } catch (SQLException e) {
            System.out.print(e.getMessage());
        }
            //TODO: drive behavior
        try {
                //SDOPanelCtl.loadShapesFromFile("dbsource/points.csv");
            SDOPanelCtl.setModel(ObjectEntity.loadShapesFromDb(dbc));
            SDOPanelCtl.getView().repaint();
            //} catch (IOException e) {
            //    e.printStackTrace();
            //}
        } catch (NullPointerException | SQLException e) {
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
}

