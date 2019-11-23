package cz.vutbr.fit.pdb.app.model;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

public abstract class TemporalEntity extends Entity {

    protected int oid;
    protected Timestamp vfrom;
    protected Timestamp vto;

    protected static final String OID_FIELD = "oid";

    protected static final String TSQL_VALID = "SELECT distinct t."+ID_FIELD+", t."+OID_FIELD+", t.vfrom, t.vto " +
            "FROM "+TABLE_NAME+" t WHERE t."+OID_FIELD+"= ? AND validtime(t.vfrom, t.vto, ?)=1";

    public boolean oidIsValid(int oid, Timestamp time) throws SQLException, NotFoundException  {
        try {
            PreparedStatement ps = conn.prepareStatement(TSQL_VALID);
            ps.setInt(1, id);
            ps.setTimestamp(2, time);

            if (ps.executeQuery().next())
                return true;
            else throw new NotFoundException();

        } catch (NotFoundException e) {
        } catch (SQLException e) {
        }
        return false;
    }

    public boolean IsValid(Timestamp time) throws SQLException, NotFoundException {
        return oidIsValid(this.oid, time);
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
    public abstract int tInsert();
    public abstract int tUpdate();
    public abstract void tDelete();
    public abstract List tSelect(Timestamp vfrom, Timestamp vto) throws NotFoundException;
}