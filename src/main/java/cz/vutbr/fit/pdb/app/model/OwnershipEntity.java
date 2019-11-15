package cz.vutbr.fit.pdb.app.model;

import java.sql.Timestamp;

public class OwnershipEntity extends Entity {
    private  int ownership_id;
    private int owner_fk;
    private int oid_fk;
    private Timestamp vfrom;
    private Timestamp vto;

    public OwnershipEntity(int ownership_id, int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto) {
        this.ownership_id = ownership_id;
        this.owner_fk = owner_fk;
        this.oid_fk = oid_fk;
        this.vfrom = vfrom;
        this.vto = vto;
    }

    public int getOwnership_id() {
        return ownership_id;
    }

    public void setOwnership_id(int ownership_id) {
        this.ownership_id = ownership_id;
    }

    public int getOwner_fk() {
        return owner_fk;
    }

    public void setOwner_fk(int owner_fk) {
        this.owner_fk = owner_fk;
    }

    public int getOid_fk() {
        return oid_fk;
    }

    public void setOid_fk(int oid_fk) {
        this.oid_fk = oid_fk;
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
}
