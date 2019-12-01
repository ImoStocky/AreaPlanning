package cz.vutbr.fit.pdb.app.model;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import oracle.jdbc.OracleResultSet;
import oracle.ord.im.OrdImage;
import oracle.spatial.geometry.JGeometry;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.lang.Exception;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.awt.*;
import java.util.*;
import java.util.List;

public class ObjectEntity extends Entity {

    static Connection dbc = null;
    // Non temporal queries
    private static final String SQL_SELECT_VALIDTIME_NOW = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o " +
            "WHERE validtime(o.vfrom, o.vto, now())=1";

    private static final String SQL_SELECT_VALIDTIME = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o " +
            "WHERE validtime(o.vfrom, o.vto, ?)=1";

    private static final String SQL_SELECT_VALIDTIME_RELATE = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o WHERE (SDO_RELATE(o.shape, ?, 'mask=ANYINTERACT') = 'TRUE') AND " + // an SQL method call needs to be on table.column, not just column
            "validtime(o.vfrom, o.vto, ?);"; // an SQL method call needs to be on table.column, not just column

    private static final String SQL_INSERT_NEW = "INSERT INTO objects (shape, title, object_type, oid, vfrom, vto)  VALUES(?, ?, ?, seq_oid.nextval, now(), future())";

    private static final String SQL_UPDATE = "BEGIN; declare current_oid number;" +
            "UPDATE objects o set o.vto=now() where o.object_id = ? returning o.oid into current_oid;" +
            "INSERT INTO objects o SET shape=?, title=?, object_type=?, oid=current_oid, vfrom=now(), vto=?; END;";

    private static final String SQL_OBJ_IS_VALID = "SELECT o.object_id, o.oid FROM objects o WHERE o.oid = ? and validtime(o.vfrom, o.vto, ?)=1";

    private static final String SQL_ROW_EXISTS = "SELECT o.object_id, o.oid FROM objects o WHERE o.object_id = ?";

    // Nedovolujem editovat oid...
    private static final String SQL_UPDATE_TEMPORAL = "UPDATE objects SET shape=?, title=?, object_type=?, vfrom=?, vto=? where object_id=?";

    private static final String SQL_SELECT_IMAGES = "SELECT image_id, title, taken FROM images WHERE object_fk = ?";

    private int object_id;
    private JGeometry shape;
    private String title;
    private ObjectType object_type;
    private int oid;
    private Timestamp vfrom;
    private Timestamp vto;

    public enum ObjectType {
        LAND(0, "land"), HOUSE(1, "house"), PATH(2, "path"), TREES(3, "trees"), WATER_AREA(4, "water area"), RIVER(5, "river");

        ObjectType(int v, String t) {
            val = v;
            text = t;
        }

        public final int val;
        public final String text;

        public static final ObjectType getEnum(String t) {
            switch (t) { //Stupid solution
                case "land":
                    return LAND;
                case "house":
                    return HOUSE;
                case "path":
                    return PATH;
                case "trees":
                    return TREES;
                case "water_area":
                    return WATER_AREA;
                case "river":
                    return RIVER;
            }
            return LAND;
        }
    }
    //public static final Map<Integer, String> Objtype = new HashMap<Integer,String>()

    public static void setDbc(Connection dbc) {
        if (dbc == null) { // Do not allow to change class global connection
            ObjectEntity.dbc = dbc;
        }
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

    public ObjectType getObject_type() {
        return object_type;
    }

    public void setObject_type(ObjectType object_type) {
        this.object_type = object_type;
    }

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


    public static List loadShapesFromDb(Connection connection) throws SQLException {
        List<ObjectEntity> shapeList = new LinkedList<>();
        List<JGeometry> shp = new LinkedList<>();

        try (Statement stmt = connection.createStatement()) {
            try (ResultSet resultSet = stmt.executeQuery(SQL_SELECT_VALIDTIME_NOW)) {
                while (resultSet.next()) {
                    // get a JGeometry object (the Java representation of SDO_GEOMETRY data)
                    final byte[] image = resultSet.getBytes(1);
                    //final String wkt = resultSet.getString(2);
                    //System.out.println("loading " + wkt + " ...");
                    final JGeometry jGeometry;
                    try {
                        jGeometry = JGeometry.load(image);
                    } catch (Exception exception) {
                        // JGeometry.load may cause an Exception which we wrap in SQLException
                        throw new SQLException("error in JGeometry.load", exception);
                    }
                    // add a Shape object (the object drawable into Java GUI) into a list of drawable objects
                    shapeList.add(new ObjectEntity(resultSet.getInt(2),
                            jGeometry,
                            resultSet.getString(3),
                            ObjectType.getEnum(resultSet.getString(4)),
                            resultSet.getInt(5),
                            resultSet.getTimestamp(6),
                            resultSet.getTimestamp(7))
                    );
                    shp.add(jGeometry);
                    // a debug message
                    //System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            }
        }
        //return Collections.unmodifiableList(shapeList);
        //return shapeList;
        return shp;
    }

    public void saveToDb(Connection connection) throws SQLException, Exception {
        try {
            if (this.isInDb(connection, object_id, SQL_ROW_EXISTS)) {
                try (PreparedStatement preparedStatementUpdate = connection.prepareStatement(SQL_UPDATE)) {
                    preparedStatementUpdate.setObject(1, JGeometry.storeJS(connection, shape));
                    preparedStatementUpdate.setString(2, title);
                    preparedStatementUpdate.setString(3, object_type.text);
                    preparedStatementUpdate.setInt(4, oid);
                    preparedStatementUpdate.setTimestamp(5, vfrom);
                    preparedStatementUpdate.setTimestamp(6, vto);
                    preparedStatementUpdate.setInt(7, object_id);
                    // try the update id the insert failed
                    preparedStatementUpdate.executeUpdate();
                }
            }
        } catch (NotFoundException e) {
            String[] generatedKeyColumns = new String[]{"object_id"};
            try (PreparedStatement preparedStatementInsert = connection.prepareStatement(SQL_INSERT_NEW, generatedKeyColumns)) {
                preparedStatementInsert.setObject(1, JGeometry.storeJS(connection, shape));
                preparedStatementInsert.setString(2, title);
                preparedStatementInsert.setString(3, getObjectTypeFromEnum(object_type));
                preparedStatementInsert.setInt(4, oid);
                preparedStatementInsert.setTimestamp(5, vfrom);
                preparedStatementInsert.setTimestamp(6, vto);
                int affectedRows = preparedStatementInsert.executeUpdate();
                if (affectedRows == 0) {
                    throw new SQLException(ERR_INSERT);
                }
                try (ResultSet generatedKeys = preparedStatementInsert.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        this.setObject_id(generatedKeys.getInt(1));
                    } else {
                        throw new SQLException(ERR_SAVE);
                    }
                }
            }
        }
    }

    public static String getObjectTypeFromEnum(ObjectType type) {
        return type.text;
    }

    public Color[] getDrawStyle() {
        ObjectType type = getObject_type();
        switch (type) {
            case LAND:
                return new Color[]{Color.green, Color.green.brighter()};
            case HOUSE:
                return new Color[]{Color.black, Color.black.brighter()};
            case PATH:
                return new Color[]{Color.darkGray, Color.darkGray};
            case TREES:
                return new Color[]{Color.green.darker(), Color.green};
            case WATER_AREA:
                return new Color[]{Color.blue, Color.blue.brighter()};
            case RIVER:
                return new Color[]{Color.blue.darker(), Color.blue};
            default:
                return new Color[]{Color.lightGray, Color.lightGray.brighter()};
        }
    }

    public static int compareByLayer(ObjectEntity o1, ObjectEntity o2) {
        return (o1.object_type.val) - (o2.object_type.val);
    }

    public List<ImageEntity> loadImagesForObject(Connection connection) throws SQLException, NotFoundException, IOException {

        final List<ImageEntity> images = new ArrayList<>();

        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGES)) {
            preparedStatement.setInt(1, object_id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    int image_id = resultSet.getInt(1);
                    String title = resultSet.getString(2);
                    Timestamp taken = resultSet.getTimestamp(3);
                    images.add(new ImageEntity(image_id, title, taken, object_id));
                }
                if (images.isEmpty()) {
                    throw new NotFoundException();
                }
                return images;
            }
        }
    }
}
