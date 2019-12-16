package cz.vutbr.fit.pdb.app.model;

import java.sql.*;
import java.util.LinkedList;
import java.util.List;

/**
 * @author Imrich Štoffa
 * Class representing ownership relation.
 */
public class Ownership extends TemporalEntity {

    protected static final String TABLE_NAME = "ownership"; //take as example
    protected static final String ID_FIELD = "ownership_id";
    protected static final String OID_FIELD = "oid_fk";

    private int owner_fk;

    public Ownership(int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto) {
        this.id = -1;
        this.owner_fk = owner_fk;
        this.oid = oid_fk;
        this.vfrom = vfrom;
        this.vto = vto;
        setDirty(true);
        setNew(true);
    }

    private Ownership(int ownership_id, int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto) {
        this.id = ownership_id;
        this.owner_fk = owner_fk;
        this.oid = oid_fk;
        this.vfrom = vfrom;
        this.vto = vto;
        setDirty(false);
    }

    public int getOwner_fk() {
        return owner_fk;
    }

    public void setOwner_fk(int owner_fk) {
        setDirty(true);
        this.owner_fk = owner_fk;
    }

    public int getOid_fk() {
        return oid;
    }

    public void setOid_fk(int oid_fk) {
        setDirty(true);
        this.oid = oid_fk;
    }


    static final String SQL_EXIST = "select distinct t." + ID_FIELD + " from " + TABLE_NAME + " t where t." + ID_FIELD + "= ?";

    @Override
    public boolean idExists(int id) {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_EXIST);
            ps.setInt(1, id);

            if (ps.executeQuery().next()) {
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Exist query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return false;
    }

    static final String SQL_INSERT = "INSERT INTO ownership (owner_fk, oid_fk, vfrom, vto) VALUES (?,?,now(),future())";

    @Override
    public int insert() {
        final String[] genKeyCols = {"ownership_id", "vfrom", "vto"};
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_INSERT, genKeyCols);
            ps.setInt(1, owner_fk);
            ps.setInt(2, oid);
            //ps.setTimestamp(3, vfrom);
            //ps.setTimestamp(4, vto);
            ps.executeUpdate();

            ResultSet generatedKeys = ps.getGeneratedKeys();
            if (generatedKeys.next()) {
                this.setId(generatedKeys.getInt(1));
                this.setVfrom(generatedKeys.getTimestamp(2));
                this.setVto(generatedKeys.getTimestamp(3));

                setDirty(false);
                setNew(false);
                return getId();
            }
        } catch (SQLException e) {
            System.err.println("Insert query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return -1;
    }

    static final String SQL_UPDATE = "UPDATE ownership SET owner_fk=?, oid_fk=? WHERE ownership_id=?";

    @Override
    public int update() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_UPDATE);
            ps.setInt(1, owner_fk);
            ps.setInt(2, oid);
            //ps.setTimestamp(3, vfrom);
            //ps.setTimestamp(4, vto);
            ps.setInt(3, id);
            ps.executeUpdate();

            setDirty(false);
            return getId();
        } catch (SQLException e) {
            System.err.println("Update query failed " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened " + e.getMessage());
        }
        return this.id;
    }

    static final String SQL_DELETE = "UPDATE ownership o set o.vto=now() where ownership_id=? and validtime(o.vfrom,o.vto,now())=1";

    @Override
    public void delete() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
            ps.setInt(1, id);
            ps.executeUpdate();

            //Do something to mark that id did not happen ?
        } catch (SQLException e) {
            System.err.println("Delete query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
    }

    static final String SQL_SELECT = "SELECT o.OWNER_FK, o.OID_FK, o.vfrom, o.vto, o.ownership_id FROM OWNERSHIP o " +
            "where validtime(o.vfrom,o.vto, now())=1";

    @Override
    public List<Ownership> select() {
        List<Ownership> lst = new LinkedList<Ownership>();
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Ownership obj = new Ownership(rs.getInt(5), rs.getInt(1), rs.getInt(2), rs.getTimestamp(3), rs.getTimestamp(4));
                //obj.setDirty(false);
                lst.add(obj);
            }
        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return lst;
    }


    static final String TSQL_VALID = "SELECT distinct t."+ID_FIELD+", t."+OID_FIELD+", t.vfrom, t.vto " +
            "FROM "+TABLE_NAME+" t WHERE t."+OID_FIELD+"= ? AND validtime(t.vfrom, t.vto, ?)=1";
    @Override
    public boolean IsValid(Timestamp time) throws NotFoundException {
        return oidIsValid(oid, time, TSQL_VALID);
    }

    static final String TSQL_INSERT = "call insert_ownership( ?, ?, ?, ?)";

    @Override
    public int tInsert(Timestamp i_vts, Timestamp i_vte) {
        try {
            PreparedStatement ps = conn.prepareStatement(TSQL_INSERT);
            ps.setInt(1,owner_fk);
            ps.setInt(2,oid);
            ps.setTimestamp(3, i_vts == null ? now() : i_vts);
            ps.setTimestamp(4, i_vte == null ? future() : i_vte);

            ps.executeUpdate();
            setNew(false);
            setDirty(false);
        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
            return -1;
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
            return -1;
        }
        return 0;
    }


    //Watch out for the update
   /* static final String TSQL_UPDATE = "BEGIN; UPDATE ownership SET vto=? WHERE ownership_id=?; "+
            "INSERT INTO ownership (owner_fk, oid_fk, vfrom, vto) VALUES (?,?,?,?); END;";
    @Override
    public int tUpdate(Timestamp validityEnd) {
        final String[] genKeyCols = new String[]{"ownership_id"};
        try {
            PreparedStatement ps = conn.prepareStatement(TSQL_UPDATE, genKeyCols);
            ps.setTimestamp(1, validityEnd);
            ps.setInt(2, id);

            ps.setInt(3, owner_fk);
            ps.setInt(4, oid);
            ps.setTimestamp(5, vfrom);
            ps.setTimestamp(6, vto);

            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                this.setId(rs.getInt(1));
                setDirty(false);
                return getId();
            }

        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return -1;
    }*/

    final static String TSQL_UPDATE = "call t_update_ownership( ?, ?, ?, ? )";

    @Override
    public int tUpdate(Timestamp u_vts, Timestamp u_vte) {
        try {
            if (Exists()) {
                PreparedStatement ps = conn.prepareStatement(TSQL_UPDATE);
                ps.setObject(1, owner_fk);
                ps.setInt(2, oid);
                ps.setTimestamp(3, u_vts == null ? now() : u_vts);
                ps.setTimestamp(4, u_vte == null ? future() : u_vte);

                ps.executeUpdate();
                setDirty(false);

            }
        } catch (SQLException | NotFoundException e) {
            System.err.println("Temporal delete query failed" + e.getMessage());
            return -1;
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
            return  -1;
        }
        return 0;
    }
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

            }
        } catch (SQLException | NotFoundException e) {
            System.err.println("Temporal delete query failed" + e.getMessage());
            return -1;
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
            return -1;
        }
        return 0;
    }

    final String TSQL_SELECT = "SELECT o.ownership_id, o.owner_fk, o.oid_fk, o.VFROM, o.vto  FROM OWNERSHIP o WHERE validinterval(o.vfrom, o.vto, ?, ?)=1";
    @Override
    public List<Ownership> tSelect(Timestamp vts, Timestamp vte)  {
        List<Ownership> lst = new LinkedList<Ownership>();
        try {
            PreparedStatement ps = conn.prepareStatement(TSQL_SELECT);
            ps.setTimestamp(1, vts);
            ps.setTimestamp(2, vte);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Ownership obj = new Ownership(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                        rs.getTimestamp(4), rs.getTimestamp(5));
                lst.add(obj);
            }
        } catch (SQLException e) {
            System.err.println("tSelect * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return lst;
    }

    static final String SQL_SELECT_BY_OID = "SELECT ow.ownership_id, ow.owner_fk, ow.oid_fk, ow.vfrom, ow.vto " +
            "FROM ownership ow JOIN objects ob ON ow.oid_fk = ob.object_id " +
            "WHERE ob.oid IN ( SELECT oid FROM objects WHERE object_id = ?)";

    static final String TSQL_SELECT_BY_OID = "SELECT ow.ownership_id, ow.owner_fk, ow.oid_fk, ow.vfrom, ow.vto " +
            "FROM ownership ow JOIN objects ob ON ow.oid_fk = ob.object_id " +
            "WHERE validtime(ow.vfrom, ow.vto, ?)=1 AND ob.oid " +
            "IN ( SELECT oid FROM objects WHERE object_id = ?)";

    public List<Ownership> tSelectByOid(Timestamp validAt) {
        List<Ownership> lst = new LinkedList<Ownership>();
        try {
            PreparedStatement ps;
            if(validAt != null){
                ps = conn.prepareStatement(TSQL_SELECT_BY_OID);
                ps.setTimestamp(1, validAt);
                ps.setInt(2 , oid);
            } else {
                ps = conn.prepareStatement(SQL_SELECT_BY_OID);
                ps.setInt(1 , oid);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {             // ctor int ownership_id, int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto)
                Ownership obj = new Ownership(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getTimestamp(4), rs.getTimestamp(5));
                lst.add(obj);
            }
        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return lst;
    }

}
