package cz.vutbr.fit.pdb.app.model;

import java.sql.*;
import java.util.List;

/**
 * @author Imrich Štoffa
 * Abstract class representing temporal records, adds necesaty interface and variables for such table
 */
public abstract class TemporalEntity extends Entity {

    protected int oid;
    protected Timestamp vfrom;
    protected Timestamp vto;

    protected static final String TABLE_NAME = "entity"; //take as example
    protected static final String ID_FIELD = "id_entity";
    protected static final String OID_FIELD = "oid";

    static final String SQL_EXIST =
            "select distinct t."+ID_FIELD+" from "+TABLE_NAME+" t where t."+ID_FIELD+"= ?";

    static final String TSQL_VALID =
            "SELECT distinct t."+ID_FIELD+", t."+OID_FIELD+", t.vfrom, t.vto " +
            "FROM "+TABLE_NAME+" t WHERE t."+OID_FIELD+"= ? AND validtime(t.vfrom, t.vto, ?)=1";

    public boolean oidIsValid(int oid, Timestamp time, String TSQL_VALID) throws NotFoundException {
        try {
            PreparedStatement ps = conn.prepareStatement(TSQL_VALID);
            ps.setInt(1, id);
            ps.setTimestamp(2, time);

            if (ps.executeQuery().next())
                return true;
            else return false;

        } catch (SQLException e) {
            System.err.println("isValid query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        throw new NotFoundException();
    }

    public abstract boolean IsValid(Timestamp time) throws NotFoundException;
    //    return oidIsValid(this.oid, time, , TSQL_VALID);
    //}

    public int getOid() {
        return oid;
    }

    public void setOid(int oid) {
        setDirty(true);
        this.oid = oid;
    }

    public Timestamp getVfrom() {
        return vfrom;
    }
    public void setVfrom(Timestamp vfrom) {
        setDirty(true);
        this.vfrom = vfrom;
    }
    public Timestamp getVto() {
        return vto;
    }
    public void setVto(Timestamp vto) {
        setDirty(true);
        this.vto=vto;
    }

    //Set of function to allow edit of time fields
    //Unit operations
    public abstract int tInsert(Timestamp vts, Timestamp vte) ;
    public abstract int tUpdate(Timestamp vts, Timestamp vte);
    public abstract int tDelete(Timestamp vts, Timestamp vte);

    public abstract List tSelect(Timestamp vts, Timestamp vte);


}