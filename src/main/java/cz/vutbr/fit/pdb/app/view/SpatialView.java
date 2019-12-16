package cz.vutbr.fit.pdb.app.view;

import cz.vutbr.fit.pdb.app.App;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import javafx.util.Pair;
import oracle.jdbc.pool.OracleDataSource;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Arc2D;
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

/**
 * @author Imrich Štoffa
 * View class for map objects
 */
public class SpatialView extends JPanel {

    //Should be rather setModel than making public
    public List<List<ObjectEntity>> shapes;
    public List<JGeometry> control; //Multiple objects - visually depicted
    public List<ObjectEntity> results;

    public SpatialView(int xdim, int ydim) {
        super(true);
        super.setPreferredSize(new Dimension(xdim  , ydim));
        setFocusable(true);

        shapes = new LinkedList<List<ObjectEntity>>();
        control = new LinkedList<JGeometry>(); // Control shapes overlay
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
        super.paintComponent(graphics);

        //final List<JGeometry> shapeList = shapes;
        // a canvas of the Graphics context
        final Graphics2D graphics2D = (Graphics2D) graphics;
        // draw the Shape objects
        // graphics.clearRect(0,0,getWidth(),getHeight()); // Uncomment to add white
        int idx = 0;
        for (List layer: shapes) {
            if (idx < shapes.size()-1) {
                paintShapes(graphics2D, layer, Color.gray);
            } else {
                paintShapes(graphics2D, layer, null);
            }
            idx+=1;
        }

        paintShapes(graphics2D, results, Color.cyan.darker());

        paintControl(graphics2D, control, Color.ORANGE, true);
    }

    /**
     * Drawing procedure for shapes
     * @param graphics2D drawing context
     * @param shapes list of map objects
     * @param c override color to use
     */
    private void paintShapes(Graphics2D graphics2D, List<ObjectEntity> shapes, Color c) {

        Color fillCol = c;
        if (c!=null) {
            c = new Color(c.darker().getRed(), c.darker().getGreen(), c.darker().getBlue(), 100);
        }

        if (!shapes.isEmpty()) {
            try {
                for (ObjectEntity shape : shapes) {
                    if (shape.isDeleted()) continue;
                    Shape tmp = SDOFactory.jGeometryToShape(shape.getShape());
                    // draw an interior of the shape
                    switch (SDOFactory.whatShape(shape.getShape())) {
                        case POLYGON:
                        case MPOLYGON:
                        case RECT:
                        case CIRCLE:
                            if (c != null){
                                graphics2D.setPaint(c);
                            } else
                            graphics2D.setPaint(shape.getDrawStyle()[1]);
                            graphics2D.fill(tmp);
                        default:
                            ;
                    }
                    // draw a boundary of the shape
                    if (c != null){
                        graphics2D.setPaint(c.darker());
                    } else
                    graphics2D.setPaint(shape.getDrawStyle()[0]);
                    graphics2D.draw(tmp);
                }

                for (ObjectEntity shape : shapes) {
                    Shape tmp = SDOFactory.jGeometryToShape(shape.getShape());
                    if (c != null){
                        graphics2D.setPaint(c.darker());
                    } else
                    graphics2D.setPaint(shape.getDrawStyle()[0]);
                    if (shape.getTitle() != null)
                        graphics2D.drawString(shape.getTitle(), (float) tmp.getBounds2D().getMinX(), (float) tmp.getBounds2D().getMinY()-5);
                }
            } catch (Exception e) {
                System.err.println(e.getMessage());
            }
        }
    }

    /**
     * Equivalent procedure as previous but to draw list of jGeometry
     * @param graphics2D draw context
     * @param shapes list of jGeometry shapes to draw
     * @param c color to use for drawing
     * @param fill if object is to be filled also
     */
    private void paintControl(Graphics2D graphics2D, List<JGeometry> shapes, Color c, boolean fill) {

        Color fillCol = new Color(c.darker().getRed(),c.darker().getGreen(),c.darker().getBlue(),100);
        if (!shapes.isEmpty()) {
            try {
                for (JGeometry shape : shapes) {

                    Shape tmp = SDOFactory.jGeometryToShape(shape);
                    // draw an interior of the shape
                    graphics2D.setPaint(c);
                    /*graphics2D.setStroke((new BasicStroke(
                            1f,
                            BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND,
                            1f,
                            new float[] {2f},
                            0f)));*/

                    graphics2D.draw(tmp);
                    // draw a boundary of the shape
                    if (fill) {
                        switch(SDOFactory.whatShape(shape)) {
                            case POLYGON:
                            case MPOLYGON:
                            case RECT:
                            case CIRCLE:
                                graphics2D.setPaint(fillCol);
                                graphics2D.fill(tmp);
                            default:
                                ;
                        }
                    }
                }
            } catch (Exception e) {;}
        }
    }
}
