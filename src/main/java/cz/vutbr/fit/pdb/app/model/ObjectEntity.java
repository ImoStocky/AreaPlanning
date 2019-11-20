package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;
import java.sql.Timestamp;
import java.lang.Exception;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Struct;
import oracle.jdbc.pool.OracleDataSource;
import oracle.spatial.geometry.JGeometry;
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

public class ObjectEntity extends Entity{

    private static final String SQL_SELECT = "SELECT o.shape, o.shape.Get_WKT() FROM objects o"; // an SQL method call needs to be on table.column, not just column
    private static final String SQL_INSERT_NEW = "INSERT INTO objects (shape, title, object_type, oid, vfrom, vto)  VALUES( ?, ?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE = "UPDATE objects SET shape=?, title=?, object_type=?, oid=?, vfrom=?, vto=? where object_id=?";
    private static final String SQL_SELECT_ANY = "SELECT object_id FROM objects WHERE object_id = ?";

    private int object_id;
    private JGeometry shape;
    private String title;
    private ObjectType object_type;
    private int oid;
    private Timestamp vfrom;
    private Timestamp vto;

    public enum ObjectType {
        LAND, HOUSE, PATH, TREES, WATER_AREA, RIVER
    }

    public ObjectEntity(int object_id, JGeometry shape, String title, ObjectType object_type, int oid, Timestamp vfrom, Timestamp vto) {
        this.object_id = object_id;
        this.shape = shape;
        this.title = title;
        this.object_type = object_type;
        this.oid = oid;
        this.vfrom = vfrom;
        this.vto = vto;
    }

    public int getObject_id() {
        return object_id;
    }

    public void setObject_id(int object_id) {
        this.object_id = object_id;
    }

    public JGeometry getShape() {
        return shape;
    }

    public void setShape(JGeometry shape) {
        this.shape = shape;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public ObjectType getObject_type() { return object_type; }

    public void setObject_type(ObjectType object_type) { this.object_type = object_type; }

    public int getOid() {
        return oid;
    }

    public void setOid(int oid) {
        this.oid = oid;
    }

    public Timestamp getVfrom() {
        return vfrom;
    }

    public void setVfrom(Timestamp vfrom) {
        this.vfrom = vfrom;
    }

    public Timestamp getVto() {
        return vto;
    }

    public void setVto(Timestamp vto) {
        this.vto = vto;
    }



    public List<Shape> loadShapesFromDb(Connection connection) throws SQLException, SDOFactory.JGeometryToShapeException {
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
                    shapeList.add(SDOFactory.jGeometryToShape(jGeometry));
                    // a debug message
                    System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            }
        }
        return Collections.unmodifiableList(shapeList);
    }

    public void saveToDb(Connection connection) throws SQLException, Exception {
        try {
            if (this.isInDb(connection, object_id, SQL_SELECT_ANY )) {
                try (PreparedStatement preparedStatementUpdate = connection.prepareStatement(SQL_UPDATE)) {
                    preparedStatementUpdate.setObject(1, JGeometry.storeJS(connection, shape));
                    preparedStatementUpdate.setString(2, title);
                    preparedStatementUpdate.setString(3, getObjetTypeFromEnum(object_type));
                    preparedStatementUpdate.setInt(4, oid);
                    preparedStatementUpdate.setTimestamp(5, vfrom);
                    preparedStatementUpdate.setTimestamp(6, vto);
                    preparedStatementUpdate.setInt(7, object_id);
                    // try the update id the insert failed
                    preparedStatementUpdate.executeUpdate();
                }
            }
        }
        catch (NotFoundException e ){
            String[] generatedKeyColumns = new String[]{"object_id"};
            try (PreparedStatement preparedStatementInsert = connection.prepareStatement(SQL_INSERT_NEW, generatedKeyColumns)) {
                preparedStatementInsert.setObject(1, JGeometry.storeJS(connection, shape));
                preparedStatementInsert.setString(2, title);
                preparedStatementInsert.setString(3, getObjetTypeFromEnum(object_type));
                preparedStatementInsert.setInt(4, oid);
                preparedStatementInsert.setTimestamp(5, vfrom);
                preparedStatementInsert.setTimestamp(6, vto);
                int affectedRows = preparedStatementInsert.executeUpdate();
                if(affectedRows == 0) {
                    throw new SQLException(ERR_INSERT);
                }
                try (ResultSet generatedKeys = preparedStatementInsert.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        this.setObject_id(generatedKeys.getInt(1));
                    }
                    else {
                        throw new SQLException(ERR_SAVE);
                    }
                }
            }
        }
    }

    public String getObjetTypeFromEnum(ObjectType type){
        switch (type) {
            case LAND: return  "land";
            case HOUSE: return  "house";
            case PATH: return  "path";
            case TREES: return  "trees";
            case WATER_AREA: return  "water area";
            case RIVER: return  "river";
            default: return "unknown";
            }
    }

    public Color[] getDrawStyle() {
        ObjectType type = getObject_type();
        switch (type) {
            case LAND: return  new Color[]{Color.green, Color.green.brighter()};
            case HOUSE: return  new Color[]{Color.black, Color.black.brighter()};
            case PATH: return  new Color[]{Color.darkGray, Color.darkGray};
            case TREES: return  new Color[]{Color.green.darker(), Color.green};
            case WATER_AREA: return  new Color[]{Color.blue, Color.blue.brighter()};
            case RIVER: return  new Color[]{Color.blue.darker(), Color.blue};
            default: return  new Color[]{Color.lightGray, Color.lightGray.brighter()};
        }
    }

    public static int compareByLayer(ObjectEntity o1, ObjectEntity o2) {
        //int x = ((int)o1.getObject_type())-((int)o2.getObject_type());
        return 0;
    }
}
