package cz.vutbr.fit.pdb.app.view;

import cz.vutbr.fit.pdb.app.App;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import oracle.jdbc.pool.OracleDataSource;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
    /**
     * Load SDO_GEOMETRY objects from a database into a list of shapes.
     *
     * @param str an opened database connection
     * @return a list of loaded shapes
     * @throws SQLException                      SQL error
     * @throws SDOFactory.JGeometryToShapeException JGeometry to Shape conversion error
     */
    public SpatialView(){
        super(true);
        super.setPreferredSize(new Dimension(500,500));
    }

    public List<Shape> loadShapesFromFile(String str) throws SDOFactory.JGeometryToShapeException, IOException {

        List lines = new ArrayList<Shape>();

        FileReader input = new FileReader(getClass().getClassLoader().getResource(str).getFile());
        BufferedReader br = new BufferedReader(input);

        String line = br.readLine();
        while (line != null) {
            Scanner in = new Scanner(line).useDelimiter(",\\s+").useLocale(Locale.ENGLISH);

            List pts = new ArrayList<JGeometry.Point>();
            while (in.hasNextFloat()) {
                double x = in.nextDouble();
                double y = in.nextDouble();
                pts.add(new JGeometry.Point(x, y));
            }
            lines.add(SDOFactory.jGeometryToShape(SDOFactory.pointsTojGeometry(pts, SDOFactory.shapes.POLYGON)));
            line = br.readLine();
        }
        br.close();

        return lines;
    }

//    public List<Shape> loadShapesFromDb(Connection connection) throws SQLException, SDOFactory.JGeometryToShapeException {
//        final List<Shape> shapeList = new LinkedList<>();
//        try (Statement stmt = connection.createStatement()) {
//            try (ResultSet resultSet = stmt.executeQuery(SQL_SELECT)) {
//                while (resultSet.next()) {
//                    // get a JGeometry object (the Java representation of SDO_GEOMETRY data)
//                    final byte[] image = resultSet.getBytes(1);
//                    final String wkt = resultSet.getString(2);
//                    System.out.println("loading " + wkt + " ...");
//                    final JGeometry jGeometry;
//                    try {
//                        jGeometry = JGeometry.load(image);
//                    } catch (Exception exception) {
//                        // JGeometry.load may cause an Exception which we wrap in SQLException
//                        throw new SQLException("error in JGeometry.load", exception);
//                    }
//                    // add a Shape object (the object drawable into Java GUI) into a list of drawable objects
//                    shapeList.add(SDOFactory.jGeometryToShape(jGeometry));
//                    // a debug message
//                    System.out.println("... loaded as " + jGeometry.toStringFull());
//                }
//            }
//        }
//        return Collections.unmodifiableList(shapeList);
//    }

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
            final List<Shape> shapeList = loadShapesFromFile("dbsource/points.csv");
            // a canvas of the Graphics context
            final Graphics2D graphics2D = (Graphics2D) graphics;
            // draw the Shape objects
            for (Shape shape : shapeList) {
                // draw an interior of the shape
                graphics2D.setPaint(Color.GRAY);
                graphics2D.fill(shape);
                // draw a boundary of the shape
                graphics2D.setPaint(Color.BLACK);
                graphics2D.draw(shape);
            }
        } catch (SDOFactory.JGeometryToShapeException | java.io.IOException exception) {
            exception.printStackTrace();
        }
    }
}
