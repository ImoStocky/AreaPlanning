package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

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

public class ObjectEntity extends SpatialEntity {

    public static Connection dbc = null;
    // Non temporal queries
    private static final String SQL_SELECT_NOW = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o " +
            "WHERE validtime(o.vfrom, o.vto, now())=1";

    private static final String SQL_SELECT = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o " +
            "WHERE validtime(o.vfrom, o.vto, ?)=1";

    private static final String SQL_SELECT_RELATE = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o WHERE (SDO_RELATE(o.shape, ?, 'mask=ANYINTERACT') = 'TRUE') AND " + // an SQL method call needs to be on table.column, not just column
            "validtime(o.vfrom, o.vto, ?)=1;"; // an SQL method call needs to be on table.column, not just column

    private static final String SQL_INSERT_NEW = "INSERT INTO objects (shape, title, object_type, oid, vfrom, vto)  VALUES(?, ?, ?, seq_oid.nextval, now(), future())";

    private static final String SQL_UPDATE = "BEGIN; declare current_oid number;" +
            "UPDATE objects o set o.vto=now() where o.object_id = ? returning o.oid into current_oid;" +
            "INSERT INTO objects o SET shape=?, title=?, object_type=?, oid=current_oid, vfrom=now(), vto=?; END";

    private static final String SQL_DELETE = "UPDATE objects o set o.vto=now() where o.object_id = ?";

    private static final String SQL_OBJ_IS_VALID = "SELECT o.oid FROM objects o WHERE o.oid = ? and validtime(o.vfrom, o.vto, ?)=1";

    private static final String SQL_ROW_EXISTS = "SELECT o.object_id FROM objects o WHERE o.object_id = ?";

    // Nedovolujem editovat oid...
    private static final String SQL_UPDATE_TEMPORAL = "UPDATE objects SET shape=?, title=?, object_type=?, vfrom=?, vto=? where object_id=?";

    protected static final String TABLE_NAME = "objects"; //take as example
    protected static final String ID_FIELD = "id_object";

    private String title;
    private ObjectType object_type;

    public boolean dirty;

    public enum ObjectType {
        LAND(0, "land"), HOUSE(1, "house"), PATH(2, "path"), TREES(3, "trees"), WATER_AREA(4, "water area"), RIVER(5, "river");
        ObjectType(int v, String t) { val=v;  text=t; }
        public final int val;
        public final String text;
        public static final ObjectType getEnum(String t) {
            switch (t){ //Stupid solution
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
        if (ObjectEntity.dbc == null) { // Do not allow to change class global connection
            ObjectEntity.dbc = dbc;
        }
    }

    public ObjectEntity(JGeometry shape) { //Minimal constructor
        this.id = -1;
        this.shape = shape;
        this.title = null;
        this.object_type = ObjectType.LAND;
        this.oid = -1;
        this.vfrom = null;
        this.vto = null;
        setDirty(true);
    }

    public ObjectEntity(JGeometry shape, String title, ObjectType object_type, Timestamp vfrom, Timestamp vto) { //Minimal constructor
        this.id = -1;
        this.shape = shape;
        this.title = null;
        this.object_type = object_type;
        this.oid = -1;
        this.vfrom = null;
        this.vto = null;
        setDirty(true);
    }

    private ObjectEntity(int object_id, JGeometry shape, String title, ObjectType object_type, int oid, Timestamp vfrom, Timestamp vto) {
        this.id = object_id;
        this.shape = shape;
        this.title = title;
        this.object_type = object_type;
        this.oid = oid;
        this.vfrom = vfrom;
        this.vto = vto;
        this.dirty = true;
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




    public static List select(Connection connection) throws SQLException {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (Statement stmt = connection.createStatement()) {
            try (ResultSet resultSet = stmt.executeQuery(SQL_SELECT_NOW)) {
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
                    ObjectEntity tmp = new ObjectEntity(resultSet.getInt(2),
                            jGeometry,
                            resultSet.getString(3),
                            ObjectType.getEnum(resultSet.getString(4)),
                            resultSet.getInt(5),
                            resultSet.getTimestamp(6),
                            resultSet.getTimestamp(7));
                    tmp.dirty = false;
                    shapeList.add(tmp);
                    //shp.add(jGeometry);
                    // a debug message
                    //System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            }
        }
        //return Collections.unmodifiableList(shapeList);
        return shapeList;
        //return shp;
    }

    public void tUpdate(Connection connection) throws SQLException {
        try {
            if (this.isInDb(connection, id, Entity.getCurrentTimeStamp(), SQL_OBJ_IS_VALID)) {
                PreparedStatement ps = connection.prepareStatement(SQL_UPDATE);
                    ps.setObject(1, JGeometry.storeJS(connection, shape));
                    ps.setString(2, title);
                    ps.setString(3, object_type.text);
                    ps.setInt(4, oid);
                    ps.setTimestamp(5, vfrom);
                    ps.setTimestamp(6, vto);
                    ps.setInt(7, id);
                    // try the update id the insert failed
                    ps.executeUpdate();
            }
        } catch (NotFoundException e) {
            String[] generatedKeyColumns = new String[]{"object_id"};
            try (PreparedStatement psi = connection.prepareStatement(SQL_INSERT_NEW, generatedKeyColumns)) {
                psi.setObject(1, JGeometry.storeJS(connection, shape));
                psi.setString(2, title);
                psi.setString(3, getObjectTypeFromEnum(object_type));
                psi.setInt(4, oid);
                psi.setTimestamp(5, vfrom);
                psi.setTimestamp(6, vto);
                int affectedRows = psi.executeUpdate();
                if(affectedRows == 0) {
                    throw new SQLException(ERR_INSERT);
                }
                ResultSet generatedKeys = psi.getGeneratedKeys();
                if (generatedKeys.next()) {
                    this.setId(generatedKeys.getInt(1));
                }
                else {
                    throw new SQLException(ERR_SAVE);
                }
            } catch (Exception insertExc) {

            }
        } catch (Exception e) {
            //some other anomaly
        }
    }



        public static String getObjectTypeFromEnum(ObjectType type) {
        return type.text;
    }

    public Color[] getDrawStyle() {
        ObjectType type = getObject_type();
        switch (type) {
            case LAND: return  new Color[]{Color.GREEN.darker(), Color.GREEN};
            case HOUSE: return  new Color[]{Color.black, Color.black.brighter()};
            case PATH: return  new Color[]{Color.darkGray, Color.darkGray};
            case TREES: return  new Color[]{Color.DARK_GRAY, Color.GREEN.darker().darker().darker()};
            case WATER_AREA: return  new Color[]{Color.blue, Color.blue.brighter()};
            case RIVER: return  new Color[]{Color.blue.darker(), Color.blue};
            default: return  new Color[]{Color.lightGray, Color.lightGray.brighter()};
        }
    }

    public static int compareByLayer(ObjectEntity o1, ObjectEntity o2) {
        return (o1.object_type.val)-(o2.object_type.val);
    }


    @Override
    public int insert() {return -1;}

    @Override
    public int update() {return -1;}

    @Override
    public void delete() {
        try {
            if (this.Exists()) {
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
                ps.setInt(1, id);
                // try the update id the insert failed
                ps.executeUpdate();
            }
        } catch (NotFoundException e) {
        } catch (SQLException e) {
        }
    }

    @Override
    public List<Ownership> select() {return null;}

    @Override
    public int tInsert() {return -1;}
    @Override
    public int tUpdate() {return -1;}
    @Override
    public void tDelete() {}
    @Override
    public List<Ownership> tSelect(Timestamp vfrom, Timestamp vto) throws NotFoundException {return null;}
}
