package cz.vutbr.fit.pdb.app.view;

import cz.vutbr.fit.pdb.app.App;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import oracle.jdbc.pool.OracleDataSource;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Point2D;
import java.io.*;
import java.net.URI;
import java.net.URL;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.List;


public class SpatialView extends JPanel {

    //Should be rather setModel than making public
    public List<JGeometry> shapes;
    public int selected;
    //List<Integer> selected;
    //List<Integer> selLeft;

    public SpatialView(int xdim, int ydim) {
        super(true);
        super.setPreferredSize(new Dimension(xdim  , ydim));

        shapes = new ArrayList<JGeometry>();
        selected = -1;
    }

    /**
     * Invoked by Swing to draw components. Applications should not invoke paint
     * directly, but should instead use the repaint method to schedule the
     * component for redrawing.
     *
     * @param graphics the Graphics context in which to paint
     */
    @Override
    public void paintComponent(Graphics graphics) {
        try {
            // load a list of Shape objects to draw from the database
            //TODO: consider that this should be copy... how to copy in
            //final List<JGeometry> shapeList = shapes;
            // a canvas of the Graphics context
            final Graphics2D graphics2D = (Graphics2D) graphics;
            // draw the Shape objects
            graphics.clearRect(0,0,getWidth(),getHeight());
            int idx = 0;
            for (JGeometry shape : shapes) {

                Shape tmp = SDOFactory.jGeometryToShape(shape);
                // draw an interior of the shape
                graphics2D.setPaint(Color.GRAY);
                graphics2D.fill(tmp);
                // draw a boundary of the shape
                graphics2D.setPaint(Color.BLACK);
                graphics2D.draw(tmp);

            }

            if (selected > -1 && selected < shapes.size()) {
                //for (JGeometry shape : shapes) {

                    Shape tmp = SDOFactory.jGeometryToShape(shapes.get(selected));
                    // draw an interior of the shape
                    graphics2D.setPaint(Color.orange);
                    graphics2D.fill(tmp);
                    // draw a boundary of the shape
                    graphics2D.setPaint(Color.RED);
                    graphics2D.draw(tmp);


                //    idx += 1;
                //}
            }

        } catch (SDOFactory.JGeometryToShapeException exception) {
            exception.printStackTrace();
            //TODO: Log error maybe ?
        }
    }
}
