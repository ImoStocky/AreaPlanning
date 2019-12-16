package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

import java.io.IOException;
import java.sql.*;
import java.lang.Exception;


import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * @author Imrich Štoffa
 * Class representing map objects containing the shape.
 */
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



    public ObjectEntity(JGeometry shape) {
        this.id = -1;
        this.shape = shape;
        this.title = null;
        this.object_type = ObjectType.LAND;
        this.oid = -1;
        this.vfrom = null;
        this.vto = null;
    }

    public ObjectEntity(JGeometry shape, String title, ObjectType object_type, Timestamp vfrom, Timestamp vto) { //Minimal constructor
        this.id = -1;
        this.shape = shape;
        this.title = null;
        this.object_type = object_type;
        this.oid = -1;
        this.vfrom = null;
        this.vto = null;
    }

    private ObjectEntity(int object_id, JGeometry shape, String title, ObjectType object_type, int oid, Timestamp vfrom, Timestamp vto) {
        this.id = object_id;
        this.shape = shape;
        this.title = title;
        this.object_type = object_type;
        this.oid = oid;
        this.vfrom = vfrom;
        this.vto = vto;
        setNew(false);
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

    final static String SQL_INSERT = "Insert into OBJECTS o (o.shape, o.title, o.object_type, o.OID, o.vfrom, o.vto) " +
            "values (?,?,?,SEQ_OID.nextval,now(),future())";
    @Override
    public int insert() {
        String[] genCols = {"object_id", "oid", "vfrom", "vto"};
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, genCols)) {

                ps.setObject(1, JGeometry.storeJS(conn, shape));
                ps.setString(2, title);
                ps.setString(3, object_type.text);

                int x = ps.executeUpdate();
                try (ResultSet rs= ps.getGeneratedKeys()) {

                if (rs.next()) {
                    setId(rs.getInt(1));
                    setOid(rs.getInt(2));
                    setVfrom(rs.getTimestamp(3));
                    setVto(rs.getTimestamp(4));
                }
                setDirty(false);
                setNew(false);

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

    final static String SQL_UPDATE = "UPDATE OBJECTS set shape=?, title=?, object_type=? where OBJECT_ID=?";
    @Override
    public int update() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_UPDATE);
            ps.setObject(1, JGeometry.storeJS(shape, conn));
            ps.setString(2, title);
            ps.setString(3, object_type.text);
            //ps.setInt(4, oid);
            //ps.setTimestamp(5, vfrom);
            //ps.setTimestamp(6, vto);
            ps.setInt(4, id);
            // try the update id the insert failed
            ps.executeUpdate();
            setNew(false);
            setDirty(false);
            return id;
        //} catch (NotFoundException e) {
        } catch (SQLException e) {
            System.err.println("Update query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return -1;
    }

    final static String SQL_DELETE = "UPDATE OBJECTS set vto=now() where OBJECT_ID in " +
            "(select o.object_id from objects o where validtime(o.vfrom,o.vto,now())=1 and oid = ?)";
    @Override
    public void delete() {
        try {
        //    if (this.Exists()) {
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
                ps.setInt(1, oid);
                // try the update id the insert failed
                ps.executeUpdate();
        //    }
        //} catch (NotFoundException e) {
        } catch (SQLException e) {
        }
    }

    final static String SQL_SELECT_ID = "SELECT o.shape, o.object_id, o.title, o.object_type, o.oid, o.vfrom, o.vto " +
            "FROM objects o WHERE o.object_id=?";

    public ObjectEntity select(int id) {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ID)) {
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
            "FROM objects o WHERE validtime(o.vfrom, o.vto, now())=1";

    @Override
    public List<ObjectEntity> select() {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (Statement ps = conn.createStatement()) {
            try (ResultSet resultSet = ps.executeQuery(SQL_SELECT)) {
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

   /* final static String TSQL_UPDATE = "update objects set vto = ? where object_id = " +
            "(SELECT a.OBJECT_ID FROM objects a " +
            "LEFT OUTER JOIN OBJECTS b ON a.oid = b.oid AND a.vfrom < b.VFROM " +
            "WHERE b.OBJECT_id IS NULL and a.oid = ?)" +
            "INSERT INTO objects o SET shape=?, title=?, object_type=?, oid=current_oid, vfrom=?, vto=?; END";*/

    final static String TSQL_INSERT = "Insert into OBJECTS o (o.shape, o.title, o.object_type, o.OID, o.vfrom, o.vto) " +
            "values (?,?,?,SEQ_OID.nextval,?,?)";

    @Override
    public int tInsert(Timestamp vts, Timestamp vte) {
        String[] genCols = {"object_id", "oid", "vfrom", "vto"};
        try (PreparedStatement ps = conn.prepareStatement(TSQL_INSERT, genCols)) {

            ps.setObject(1, JGeometry.storeJS(conn, shape));
            ps.setString(2, title);
            ps.setString(3, object_type.text);
            ps.setTimestamp(4, vts);
            ps.setTimestamp(5, vte);

            int x = ps.executeUpdate();
            try (ResultSet rs= ps.getGeneratedKeys()) {

                if (rs.next()) {
                    setId(rs.getInt(1));
                    setOid(rs.getInt(2));
                    setVfrom(rs.getTimestamp(3));
                    setVto(rs.getTimestamp(4));
                }
                setDirty(false);
                setNew(false);

                return id;

            } catch (SQLException e) {
                System.err.println("While temporal inserting ObjectEntity" + e.getMessage());
            }
            // catch (NotFoundException e) {
        } catch (SQLException e) {
            System.err.println("TInsert query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return -1;
    }

    final static String TSQL_UPDATE = "call t_update_object( ?, ?, ?, ?, ?, ? )";

    @Override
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
                setNew(false);
                setDirty(false);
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

    @Override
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

                setNew(false);
                setDirty(false);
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
            "WHERE validinterval(o.vfrom, o.vto, ?, ?)=1";

    @Override
    public List<ObjectEntity> tSelect(Timestamp d_vts, Timestamp d_vte) {
        List<ObjectEntity> shapeList = new LinkedList<>();
        //List<JGeometry> shp = new LinkedList<>();

        try (PreparedStatement ps = conn.prepareStatement(TSQL_SELECT)) {
            ps.setTimestamp(1, d_vts);
            ps.setTimestamp(2, d_vte);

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
            "FROM objects a, objects g WHERE (a.oid=? AND g.OBJECT_TYPE = ? and validinterval(a.vfrom,a.vto,g.vfrom,g.vto)=1) " +
            " and g.oid<>a.oid AND " +
            " validinterval(a.vfrom, a.vto, ?, ?)=1 and " +
            " validinterval(g.vfrom, g.vto, ?, ?)=1 and " +
            "NOT EXISTS ( " +
            " select 1 from objects f " +
            " where (f.OBJECT_type = g.OBJECT_TYPE) and f.oid<>a.oid and " +
            " (SDO_GEOM.SDO_DISTANCE(a.shape, g.shape) > SDO_GEOM.SDO_DISTANCE(a.shape, f.shape)) and " +
            " validinterval(a.vfrom,a.vto,f.vfrom,f.vto)=1 and validinterval(f.vfrom, f.vto, ?, ?)=1 )"; //Smaller does not exist

    public static double nearest(ObjectEntity A, ObjectType type, List<ObjectEntity> near, Timestamp vfrom, Timestamp vto) {
        int nearest_id = -1;
        try (PreparedStatement ps = conn.prepareStatement(SQL_NEAREST)) {
            ps.setInt(1, A.getOid());
            ps.setString(2, type.text);
            int p = 3;
            ps.setTimestamp(p++, vfrom);
            ps.setTimestamp(p++, vto);
            ps.setTimestamp(p++, vfrom);
            ps.setTimestamp(p++, vto);
            ps.setTimestamp(p++, vfrom);
            ps.setTimestamp(p++, vto);

            ResultSet rs = ps.executeQuery();

            double min = -1;
            while (rs.next()) {
                if (min < 0) {
                    min = rs.getDouble(1);
                }
                min = min < rs.getDouble(1) ?  min : rs.getDouble(2);
                nearest_id = rs.getInt(2);

                near.add(A.select(nearest_id));
            }
            return min;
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


    final static String SQL_SUM_AREA_IN = "SELECT SUM(SDO_GEOM.SDO_AREA(SDO_GEOM.SDO_INTERSECTION(a.shape, ? ,1), 1)) FROM " +
            "objects a WHERE a.object_type=? AND validinterval(a.vfrom,a.vto, ?, ?)=1 AND " +
            "SDO_RELATE(a.shape, ?, 'mask=anyinteract') = 'TRUE'";

    public static double sumArea(JGeometry selection, ObjectType type, Timestamp now) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SUM_AREA_IN)) {
            int p = 1;
            ps.setObject(p++, JGeometry.storeJS(conn, selection));
            ps.setString(p++, type.text);
            ps.setTimestamp(p++, now);
            ps.setTimestamp(p++, now);
            ps.setObject(p++, JGeometry.storeJS(conn, selection));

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
            "objects a WHERE a.object_type=? AND validinterval(a.vfrom,a.vto, ?,?)=1";

    public static double sumArea(ObjectType type, Timestamp now) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SUM_AREA)) {
            ps.setString(1, type.text);
            ps.setTimestamp(2, now);
            ps.setTimestamp(3, now);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            System.err.println("sumArea query failed " + e.getMessage());
        }
        return -1;
    }

    //Note B objects holds validty
    final static String SQL_INTERACTS = "SELECT a.object_id, b.object_id from objects a, objects b " +
            "where a.oid <> b.oid and b.oid = ? and a.object_type = ? and " +
            "SDO_RELATE(b.shape, a.shape, ?)=? and " +
            "VALIDINTERVAL(a.VFROM, a.VTO, b.vfrom, b.vto)=1 and " +
            "validinterval(a.vfrom, a.vto, ?, ?)=1";

    public List<ObjectEntity> interacts(ObjectType typeA, boolean match, String how, Timestamp vts, Timestamp vte) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INTERACTS)) {
            ps.setInt(1, getOid());
            ps.setString(2, typeA.text);
            ps.setString(3, "mask="+how);
            ps.setTimestamp(5, vts);
            ps.setTimestamp(6, vte);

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

    final static String SQL_INTEREACTED_INTERVAL = "SELECT a.object_id, b.object_id from objects a, objects b " +
            "where a.object_type = ? and b.object_type = ? and a.oid <> b.oid and " +
            "SDO_RELATE(a.shape, b.shape, ?)=? and " +
            "VALIDINTERVAL(a.VFROM, a.VTO, b.VFROM, b.VTO)=1 and " +
            "validinterval(a.vfrom, a.vto, ?, ?)=1 and " +
            "validinterval(b.vfrom, b.vto, ?, ?)=1 "; //Theres no anchor into time here

    public static List<ObjectEntity> interactions(ObjectType typeA, ObjectType typeB, boolean match, String how, Timestamp vts, Timestamp vte) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INTEREACTED_INTERVAL)) {
            ps.setString(1, typeA.text);
            ps.setString(2, typeB.text);
            //ps.setTimestamp(3, now());
            ps.setString(3, "mask="+how);
            if (match)
                ps.setString(4, "TRUE");
            else
                ps.setString(4, "FALSE");
            int p = 5;
            ps.setTimestamp(p++, vts);
            ps.setTimestamp(p++, vte);
            ps.setTimestamp(p++, vts);
            ps.setTimestamp(p++, vte);

            ResultSet rs = ps.executeQuery();

            List<ObjectEntity> l  = new ArrayList<ObjectEntity>();
            while (rs.next()) {
                l.add(new ObjectEntity(null).select(rs.getInt(1)));
                if (typeA!=typeB)
                l.add(new ObjectEntity(null).select(rs.getInt(2)));
            }
            return l;
        } catch (SQLException e) {
            System.err.println("Interacts query failed " + e.getMessage());
        }
        return null;
    }

    private static final String SQL_SELECT_IMAGES = "SELECT image_id, title, taken FROM images WHERE object_fk in " +
            "(select object_id from objects where oid=?)";

    public List<ImageEntity> loadImagesForObject(Connection connection) throws SQLException, NotFoundException, IOException {

        final List<ImageEntity> images = new LinkedList<>();

        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGES)) {
            preparedStatement.setInt(1, oid);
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

    private final String TSQL_NUM_OF_OWNERS = "SELECT COUNT(*) FROM ( " +
            "SELECT  ow.owner_fk FROM ownership ow " +
            "JOIN objects ob    " +
            "ON ob.object_id = ow.oid_fk   " +
            "WHERE ob.oid = ?  AND validinterval (ow.vfrom, ow.vto, ? , ?) = 1 " +
            " GROUP BY ow.owner_fk )";

    /**
     * Return number of owners for given period of time
     * @return
     */
    public int numberOfOwners(Timestamp vfrom, Timestamp vto) {
        try (PreparedStatement ps = conn.prepareStatement(TSQL_NUM_OF_OWNERS)) {
            ps.setInt(1,  oid);
            ps.setTimestamp(2, vfrom == null ? this.vfrom : vfrom);
            ps.setTimestamp(3, vto == null ? this.vto : vto);
            ResultSet rs = ps.executeQuery();
            if(rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        return -1;
    }
}
