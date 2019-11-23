package cz.vutbr.fit.pdb.app.model;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedList;
import java.util.List;

public class Ownership extends TemporalEntity {

    protected static final String TABLE_NAME = "ownership"; //take as example
    protected static final String ID_FIELD = "ownership_id";

    private int owner_fk;

    public Ownership(int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto) {
        this.id = -1;
        this.owner_fk = owner_fk;
        this.oid = oid_fk;
        this.vfrom = vfrom;
        this.vto = vto;
        setDirty(true);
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

    @Override
    public int insert() {return -1;}
    @Override
    public int update() {return -1;}
    @Override
    public void delete() {}
    @Override
    public List<Ownership> select() {return null;}

    @Override
    public int tInsert() {return -1;}
    @Override
    public int tUpdate() {return -1;}
    @Override
    public void tDelete() {}
    @Override
    public List<Ownership> tSelect(Timestamp vfrom, Timestamp vto) throws NotFoundException {
        final String SQL_SELECT = "SELECT o.ownership_id, o.owner_fk, o.oid_fk, o.VFROM, o.vto  FROM OWNERSHIP o WHERE validtime(o.vfrom, o.vto, ?)=1";
        List<Ownership> lst = new LinkedList<Ownership>();
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
            ps.setTimestamp(1, vfrom);
            ResultSet rs = ps.executeQuery();

            if (!rs.first()) {
                throw new NotFoundException();
            }
            while (rs.next()) {
                Ownership obj = new Ownership(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                        rs.getTimestamp(4), rs.getTimestamp(5));
                //obj.setDirty(false);
                lst.add(obj);
            }
        } catch (SQLException e) {
        }
        return lst;
    }
}
