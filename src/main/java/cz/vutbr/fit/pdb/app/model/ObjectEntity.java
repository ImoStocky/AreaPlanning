package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

import java.io.IOException;
import java.sql.*;
import java.lang.Exception;


import java.awt.*;
import java.util.*;
import java.util.List;

public class ObjectEntity extends SpatialEntity {

    public static Connection dbc = null;
    // Non temporal queries

    protected static final String TABLE_NAME = "objects"; //take as example
    protected static final String ID_FIELD = "object_id";

    private String title;
    private ObjectType object_type;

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
                case "water area":
                    return WATER_AREA;
                case "river":
                    return RIVER;
            }
            return LAND;
        }
    }
    //public static final Map<Integer, String> Objtype = new HashMap<Integer,String>()



    public ObjectEntity(JGeometry shape) { //Minimal constructor
        this.id = -1;
        this.shape = shape;
        this.title = null;
        this.object_type = ObjectType.LAND;
        this.oid = -1;
        this.vfrom = null;
        this.vto = null;
        setNew(true);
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
        setDirty(false);
    }

    public JGeometry getShape() {
        return shape;
    }

    public void setShape(JGeometry shape) {
        setDirty(true);
        this.shape = shape;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        setDirty(true);
        this.title = title;
    }

    public ObjectType getObject_type() { return object_type; }

    public void setObject_type(ObjectType object_type) {
        setDirty(true);
        this.object_type = object_type;
    }


    public static String getObjectTypeFromEnum(ObjectType type) {
        return type.text;
    }

    public Color[] getDrawStyle() {
        ObjectType type = getObject_type();
        switch (type) {
            case LAND: return  new Color[]{Color.GREEN.darker(), Color.GREEN};
            case HOUSE: return  new Color[]{Color.darkGray, Color.gray};
            case PATH: return  new Color[]{Color.darkGray, Color.darkGray};
            case TREES: return  new Color[]{Color.DARK_GRAY, Color.GREEN.darker().darker().darker()};
            case WATER_AREA: return  new Color[]{Color.cyan.darker(), Color.cyan};
            case RIVER: return  new Color[]{Color.blue.darker(), Color.blue};
            default: return  new Color[]{Color.lightGray, Color.lightGray.brighter()};
        }
    }

    public static int compareByLayer(ObjectEntity o1, ObjectEntity o2) {
        return (o1.object_type.val)-(o2.object_type.val);
    }

    final static String SQL_EXIST = "Select o.object_id from objects o where o.object_id = ?";
    @Override
    public boolean idExists(int id) throws NotFoundException {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_EXIST);
            ps.setInt(1, id);

            try(ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                } else return false;
            } catch (SQLException e) {
                System.err.println("Exist query failed " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("Exist query preparation failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        throw new NotFoundException();
    }

    final static String SQL_INSERT = "Insert into OBJECTS o (o.shape, o.title, o.object_type, o.OID, o.vfrom, o.vto) values (?,?,?,SEQ_OID.nextval,?,?)";
    @Override
    public int insert() {
        String[] genCols = {"object_id", "oid"};
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, genCols)) {

                ps.setObject(1, JGeometry.storeJS(conn, shape));
                ps.setString(2, title);
                ps.setString(3, object_type.text);

                if (vfrom==null) {
                    setVfrom(now());
                }
                if (vto==null) {
                    setVto(future());
                }

                ps.setTimestamp(4, vfrom);
                ps.setTimestamp(5, vto);

                // try the update id the insert failed

                int x = ps.executeUpdate();
                try (ResultSet rs= ps.getGeneratedKeys()) {

                 if (rs.next()) {
                    setId(rs.getInt(1));
                    setOid(rs.getInt(2));
                }
                setDirty(false);
                return id;

                } catch (SQLException e) {
                    System.err.println("While inserting ObjectEntity" + e.getMessage());
                }
        // catch (NotFoundException e) {
        } catch (SQLException e) {
            System.err.println("Insert query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return -1;
    }

    //TODO: odladit
    final static String SQL_UPDATE = "UPDATE OBJECTS set shape=?, title=?, object_type=?, oid=?, vfrom=?, vto=? where OBJECT_ID=?";
    @Override
    public int update() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_UPDATE);
            ps.setObject(1, JGeometry.storeJS(shape, conn));
            ps.setString(2, title);
            ps.setString(3, object_type.text);
            ps.setInt(4, oid);
            ps.setTimestamp(5, vfrom);
            ps.setTimestamp(6, vto);
            ps.setInt(7, id);
            // try the update id the insert failed
            ps.executeUpdate();
            return id;
        //} catch (NotFoundException e) {
        } catch (SQLException e) {
            System.err.println("Update query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_DELETE = "DELETE from OBJECTS where OBJECT_ID=?";
    @Override
    public void delete() {
        try {
        //    if (this.Exists()) {
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
                ps.setInt(1, id);
                // try the update id the insert failed
                ps.executeUpdate();
                setDeleted(true);
        //    }
        //} catch (NotFoundException e) {
        } catch (SQLException e) {
        }
    }

    final static String SQL_SELECT_ID = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o ";

    public ObjectEntity select(int id) {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (PreparedStatement ps = conn.prepareStatement(SQL_SELECT+" WHERE o."+ID_FIELD+"=?")) {
            ps.setInt(1, id);
            try (ResultSet resultSet = ps.executeQuery()) {
                while (resultSet.next()) {
                    // get a JGeometry object (the Java representation of SDO_GEOMETRY data)
                    final byte[] image = resultSet.getBytes(1);
                    //final String wkt = resultSet.getString(2);
                    //System.out.println("loading " + wkt + " ...");
                    final JGeometry shapeIn;
                    try {
                        shapeIn = JGeometry.load(image);
                    } catch (Exception exception) {
                        // JGeometry.load may cause an Exception which we wrap in SQLException
                        throw new SQLException("error in JGeometry.load", exception);
                    }
                    // add a Shape object (the object drawable into Java GUI) into a list of drawable objects
                    ObjectEntity tmp = new ObjectEntity(resultSet.getInt(2),
                            shapeIn,
                            resultSet.getString(3),
                            ObjectType.getEnum(resultSet.getString(4)),
                            resultSet.getInt(5),
                            resultSet.getTimestamp(6),
                            resultSet.getTimestamp(7));
                    shapeList.add(tmp);
                    //shp.add(jGeometry);
                    // a debug message
                    //System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            } catch (SQLException e) {
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Select query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        //return Collections.unmodifiableList(shapeList);
        return shapeList.get(0);
        //return shp;
    }

    final static String SQL_SELECT = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o ";
    @Override
    public List<ObjectEntity> select() {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (Statement ps = conn.createStatement()) {
            try (ResultSet resultSet = ps.executeQuery(SQL_SELECT+" WHERE validtime(o.vfrom, o.vto, now())=1")) {
                while (resultSet.next()) {
                    // get a JGeometry object (the Java representation of SDO_GEOMETRY data)
                    final byte[] image = resultSet.getBytes(1);
                    //final String wkt = resultSet.getString(2);
                    //System.out.println("loading " + wkt + " ...");
                    final JGeometry shapeIn;
                    try {
                        shapeIn = JGeometry.load(image);
                    } catch (Exception exception) {
                        // JGeometry.load may cause an Exception which we wrap in SQLException
                        throw new SQLException("error in JGeometry.load", exception);
                    }
                    // add a Shape object (the object drawable into Java GUI) into a list of drawable objects
                    ObjectEntity tmp = new ObjectEntity(resultSet.getInt(2),
                            shapeIn,
                            resultSet.getString(3),
                            ObjectType.getEnum(resultSet.getString(4)),
                            resultSet.getInt(5),
                            resultSet.getTimestamp(6),
                            resultSet.getTimestamp(7));
                    shapeList.add(tmp);
                    //shp.add(jGeometry);
                    // a debug message
                    //System.out.println("... loaded as " + jGeometry.toStringFull());
                }
            } catch (SQLException e) {
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Select query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        //return Collections.unmodifiableList(shapeList);
        return shapeList;
        //return shp;
    }

    final static String IS_VALID = "Select o.oid from objects where o.object_id = ? and validtime(o.vfrom, o.vto, ?)=1";
    @Override
    public boolean IsValid(Timestamp time) throws NotFoundException {
        try (PreparedStatement ps = conn.prepareStatement(IS_VALID)) {
            ps.setInt(1, id);
            ps.setTimestamp(2, time);
            try(ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                } else return false;
            } catch (SQLException e) {
            }
        } catch (SQLException e) {
        }
        throw new NotFoundException();
    }

    @Override
    public int tUpdate(Timestamp validityEnd) {
        return 0;
    }

    @Override
    public int tDelete(Timestamp validityEnd) {
        return 0;
    }

   /* final static String TSQL_UPDATE = "update objects set vto = ? where object_id = " +
            "(SELECT a.OBJECT_ID FROM objects a " +
            "LEFT OUTER JOIN OBJECTS b ON a.oid = b.oid AND a.vfrom < b.VFROM " +
            "WHERE b.OBJECT_id IS NULL and a.oid = ?)" +
            "INSERT INTO objects o SET shape=?, title=?, object_type=?, oid=current_oid, vfrom=?, vto=?; END";*/

    final static String TSQL_UPDATE = "call t_update_object( ?, ?, ?, ?, ?, ? )";

    public int tUpdate(Timestamp u_vts, Timestamp u_vte) {
        try {
            if (Exists()) {
                PreparedStatement ps = conn.prepareStatement(TSQL_UPDATE);
                ps.setObject(1, JGeometry.storeJS(conn, shape));
                ps.setString(2, title);
                ps.setString(3, object_type.text);
                ps.setInt(4, oid);
                ps.setTimestamp(5, u_vts == null ? now() : u_vts);
                ps.setTimestamp(6, u_vte == null ? future() : u_vte);

                ps.executeUpdate();
            }
        } catch (SQLException | NotFoundException e) {
            System.err.println("Temporal delete query failed " + e.getMessage());
            return -1;
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
            return  -1;
        }
        return 0;
    }
    /*
    final static String TSQL_DELETE = "update objects set vto = ? where object_id = " +
            "(SELECT a.OBJECT_ID FROM objects a " +
            "LEFT OUTER JOIN OBJECTS b ON a.oid = b.oid AND a.vfrom < b.VFROM " +
            "WHERE b.OBJECT_id IS NULL and a.oid = ?)";*/
    final static String TSQL_DELETE = "call t_delete (?,?,?,?,? )";

    public int tDelete(Timestamp d_vts, Timestamp d_vte) {
        try {
            if (Exists()) {
                PreparedStatement ps = conn.prepareStatement(TSQL_DELETE);
                ps.setString(1, TABLE_NAME);
                ps.setString(2, ID_FIELD);
                ps.setInt(3, oid);
                ps.setTimestamp(4, d_vts == null ? now() : d_vts);
                ps.setTimestamp(5, d_vte == null ? future() : d_vte);

                ps.executeUpdate();
            }
        } catch (SQLException | NotFoundException e) {
            System.err.println("Temporal delete query failed " + e.getMessage());
            return -1;
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
            return -1;
        }
        return 0;
    }

    final static String TSQL_SELECT = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o " +
            "WHERE validtime(o.vfrom, o.vto, ?)=1";
    @Override
    public List<ObjectEntity> tSelect(Timestamp validAt) {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (PreparedStatement ps = conn.prepareStatement(TSQL_SELECT)) {
            ps.setTimestamp(1, validAt);
            try (ResultSet resultSet = ps.executeQuery()) {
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
            } catch (SQLException e) {
            }

        } catch (SQLException e) {
        }
        //return Collections.unmodifiableList(shapeList);
        return shapeList;
        //return shp;
    }

    //Selecting from object that are valid in database at same timeframe
    final static String SQL_NEAREST = "SELECT SDO_GEOM.SDO_DISTANCE(a.shape, g.shape, 1), g.object_id " +
            "FROM objects a, objects g WHERE (a.object_id=? AND g.OBJECT_TYPE = ? and validinterval(a.vfrom,a.vto,g.vfrom,g.vto)=1) AND " +
            "NOT EXISTS( " +
            " select 1 from objects f " +
            " where (f.OBJECT_type = g.OBJECT_TYPE) and (g.oid <> f.oid) and " +
            "(SDO_GEOM.SDO_DISTANCE(a.shape, g.shape) > SDO_GEOM.SDO_DISTANCE(a.shape, f.shape)) " +
            ")"; //Smaller does not exist
    public static double nearest(ObjectEntity A, ObjectType type) {
        int nearest_id = -1;
        try (PreparedStatement ps = conn.prepareStatement(SQL_NEAREST)) {
            ps.setInt(1, A.getId());
            ps.setString(2, type.text);
            ResultSet rs = ps.executeQuery();

            if(rs.next()) {
                nearest_id = rs.getInt(2);
                return rs.getDouble(1);
            }
            ObjectEntity nearest = A.select(nearest_id);
        } catch (SQLException e) {
            System.err.println("Nearest query failed " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_DISTANCE = "SELECT SDO_GEOM.SDO_DISTANCE(a.shape, g.shape, 1) FROM " +
            "objects a, objects g WHERE a.object_id=? AND g.object_id=?";
    public static double distance(ObjectEntity A, ObjectEntity B) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_DISTANCE)) {
            ps.setInt(1, A.getId());
            ps.setInt(2, B.getId());
            ResultSet rs = ps.executeQuery();

            if(rs.next()) {
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            System.err.println("Distance query failed " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_CIRCUMFERENCE = "";
    public static float circumference(ObjectEntity A, ObjectEntity B) {
        return 0;
    }

    final static String SQL_SUM_AREA_IN = "SELECT SUM(SDO_GEOM.SDO_AREA(a.shape, 1)) FROM " +
            "objects a WHERE a.object_type=? AND validtime(a.vfrom,a.vto,now())=1 AND " +
            "SDO_RELATE(a.shape, ?, 'mask=anyinteract') = 'TRUE'";

    public static double sumArea(JGeometry selection, ObjectType type) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SUM_AREA_IN)) {
            ps.setString(1, type.text);
            ps.setObject(2, JGeometry.storeJS(conn, selection));
            ResultSet rs = ps.executeQuery();

            if(rs.next()) {
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            System.err.println("sumArea in selection query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("sumArea in selection query failed, could not set selection " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_SUM_AREA = "SELECT SUM(SDO_GEOM.SDO_AREA(a.shape, 1)) FROM " +
            "objects a WHERE a.object_type=? AND validtime(a.vfrom,a.vto,now())=1";

    public static double sumArea(ObjectType type) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SUM_AREA)) {
            ps.setString(1, type.text);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            System.err.println("sumArea query failed " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_INTERACTS = "SELECT a.object_id, b.object_id from objects a, objects b " +
            "where a.object_id <> b.object_id and b.object_id = ? and a.object_type = ? and " +
            "SDO_RELATE(b.shape, a.shape, ?)=? and " +
            "VALIDINTERVAL(a.VFROM, a.VTO, b.vfrom, b.vto)=1";

    public List<ObjectEntity> interacts(ObjectType typeA, boolean match, String how) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INTERACTS)) {
            ps.setInt(1, getId());
            ps.setString(2, typeA.text);
            ps.setString(3, "mask="+how);

            if (match)
                ps.setString(4, "TRUE");
            else
                ps.setString(4, "FALSE");

            ResultSet rs = ps.executeQuery();

            List<ObjectEntity> l  = new ArrayList<ObjectEntity>();
            while (rs.next()) {
                l.add(this.select(rs.getInt(1)));
            }
            return l;
        } catch (SQLException e) {
            System.err.println("Interacts query failed " + e.getMessage());
        }
        return null;
    }

    final static String SQL_CONTAINS = "SELECT a.object_id from objects a, objects b " +
            "where a.object_type = ? and b.object_type = ? and a.object_id <> b.object_id and " +
            "validtime(a.VFROM, a.vto, now())=1 and " + //Theres no anchor into time here
            "SDO_RELATE(a.shape, b.shape, ?)=? and " +
            "VALIDINTERVAL(a.VFROM, a.VTO, b.VFROM, b.VTO)=1";

    public static List<ObjectEntity> interacts(ObjectType typeA, ObjectType typeB, boolean match, String how) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_CONTAINS)) {
            ps.setString(1, typeA.text);
            ps.setString(2, typeB.text);
            ps.setString(3, "mask="+how);
            if (match)
                ps.setString(4, "TRUE");
            else
                ps.setString(4, "FALSE");

            ResultSet rs = ps.executeQuery();

            List<ObjectEntity> l  = new ArrayList<ObjectEntity>();
            while (rs.next()) {
                l.add(new ObjectEntity(null).select(rs.getInt(1)));
            }
            return l;
        } catch (SQLException e) {
            System.err.println("Interacts query failed " + e.getMessage());
        }
        return null;
    }

    private static final String SQL_SELECT_IMAGES = "SELECT image_id, title, taken FROM images WHERE object_fk = ?";

    public List<ImageEntity> loadImagesForObject(Connection connection) throws SQLException, NotFoundException, IOException {

        final List<ImageEntity> images = new LinkedList<>();

        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGES)) {
            preparedStatement.setInt(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    int image_id = resultSet.getInt(1);
                    String title = resultSet.getString(2);
                    Timestamp taken = resultSet.getTimestamp(3);
                    images.add(new ImageEntity(image_id, title, taken, id));
                }
                if (images.isEmpty()) {
                    throw new NotFoundException();
                }
                return images;
            }
        }
    }
}
