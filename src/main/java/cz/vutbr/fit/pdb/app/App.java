package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controler.SpatialController;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import cz.vutbr.fit.pdb.app.view.SpatialView;

import javafx.application.Application;
import javafx.embed.swing.SwingNode;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javax.swing.*;
import java.awt.geom.Point2D;
import java.io.IOException;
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

        //TODO: drive behavior
        try {
            SDOPanelCtl.loadShapesFromFile("dbsource/points.csv");
            ArrayList pt = new ArrayList<Point2D>();
            pt.add(new Point2D.Double(10,10));
            SDOPanelCtl.add(pt, SDOFactory.shapes.POINT);
            SDOPanelCtl.getView().repaint();
        } catch (IOException e) {
            e.printStackTrace();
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

