package cz.vutbr.fit.pdb.app;
/*
package cz.vutbr.fit.pdb.app;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import oracle.jdbc.OracleDriver;
import oracle.jdbc.pool.OracleDataSource;
/*
public class App {

    public static void main(String[] args) throws Exception {
        System.out.println("*** Oracle driver information ***");
        OracleDriver.main(args);
        System.out.println("*** Connecting to the Oracle db. and running a simple query ***");
        try {
            // create a OracleDataSource instance
            OracleDataSource ods = new OracleDataSource();
            ods.setURL("jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb");
            /**
             * *
             * To set System properties, run the Java VM with the following at
             * its command line: ... -Dlogin=LOGIN_TO_ORACLE_DB
             * -Dpassword=PASSWORD_TO_ORACLE_DB ... or set the project
             * properties (in NetBeans: File / Project Properties / Run / VM
             * Options)
             */ /*
            ods.setUser(System.getProperty("login"));
            ods.setPassword(System.getProperty("password"));
            /**
             *
             */
            // connect to the database
  /*          try (Connection conn = ods.getConnection()) {
            conn = DBConnection.getInstance();
                // create a Statement
                try (Statement stmt = conn.createStatement()) {
                    // select something from the system's dual table
                    try (ResultSet rset = stmt.executeQuery(
                            "select 1+2 as col1, 3-4 as col2 from dual")) {
                        // iterate through the result and print the values
                        while (rset.next()) {
                            System.out.println("col1: '" + rset.getString(1)
                                    + "'\tcol2: '" + rset.getString(2) + "'");
                        }
                    } // close the ResultSet
                } // close the Statement
            } // close the connection
        } catch (SQLException sqlEx) {
            System.err.println("SQLException: " + sqlEx.getMessage());
        }

    }
}
*/
import oracle.jdbc.pool.OracleDataSource;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * Hello world!
 */
public class App extends JPanel {

    private static final String SQL_SELECT = "SELECT c.geometry, c.geometry.Get_WKT() FROM city c"; // an SQL method call needs to be on table.column, not just column
    private static final short MAX_X = 150;
    private static final short MAX_Y = 150;
    private static final short WINDOW_ZOOM = 2;
    private Connection connection;

    public App(Connection connection) {
        super();
        this.connection = connection;
    }

    public static void main(String[] args) throws Exception {
        // create a OracleDataSource instance
        OracleDataSource ods = new OracleDataSource();
        ods.setURL("jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb");
        /**
         * *
         * To set System properties, run the Java VM with the following at
         * its command line: ... -Dlogin=LOGIN_TO_ORACLE_DB
         * -Dpassword=PASSWORD_TO_ORACLE_DB ... or set the project
         * properties (in NetBeans: File / Project Properties / Run / VM
         * Options)
         */
        ods.setUser(System.getProperty("login"));
        ods.setPassword(System.getProperty("password"));
        /**
         *
         */
        // connect to the database (cannot close the connection in this method, e.g., by try-with-resources, as it will be utilized asynchronously by App.paint()
        final Connection connection = ods.getConnection();
        // create GUI window
        JFrame frame = new JFrame();
        // add a panel for our geometry objects
        frame.getContentPane().add(new App(connection));
        // set properties of the window
        frame.setTitle(App.class.getCanonicalName());
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(MAX_X * WINDOW_ZOOM, MAX_Y * WINDOW_ZOOM);
        frame.setVisible(true);
        // allow to close the database connection on a window-close event
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                try {
                    connection.close();
                } catch (SQLException sqlException) {
                    sqlException.printStackTrace();
                }
            }
        });
    }

    /**
     * Load SDO_GEOMETRY objects from a database into a list of shapes.
     *
     * @param connection an opened database connection
     * @return a list of loaded shapes
     * @throws SQLException                  SQL error
     * @throws Helpers.JGeometryToShapeException JGeometry to Shape conversion error
     */
    public List<Shape> loadShapesFromDb(Connection connection) throws SQLException, Helpers.JGeometryToShapeException {
        final List<Shape> shapeList = new LinkedList<>();
        try (Statement stmt = connection.createStatement()) {
            try (ResultSet resultSet = stmt.executeQuery(SQL_SELECT)) {
                while (resultSet.next()) {
                    // get a JGeometry object (the Java representation of SDO_GEOMETRY data)
                    final byte[] image = resultSet.getBytes(1);
                    final String wkt = resultSet.getString(2);
                    System.out.println("loading " + wkt + " ...");
                    final JGeometry jGeometry;
                    try {
                        jGeometry = JGeometry.load(image);
                    } catch (Exception exception) {
                        // JGeometry.load may cause an Exception which we wrap in SQLException
                        throw new SQLException("error in JGeometry.load", exception);
                    }
                    // add a Shape object (the object drawable into Java GUI) into a list of drawable objects
                    shapeList.add(Helpers.jGeometryToShape(jGeometry));
                    // a debug message
                    System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            }
        }
        return Collections.unmodifiableList(shapeList);
    }

    /**
     * Invoked by Swing to draw components. Applications should not invoke paint
     * directly, but should instead use the repaint method to schedule the
     * component for redrawing.
     *
     * @param graphics the Graphics context in which to paint
     */
    @Override
    public void paint(Graphics graphics) {
        try {
            // load a list of Shape objects to draw from the database
            final List<Shape> shapeList = loadShapesFromDb(connection);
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
        } catch (SQLException |  Helpers.JGeometryToShapeException exception) {
            exception.printStackTrace();
        }
    }



}

