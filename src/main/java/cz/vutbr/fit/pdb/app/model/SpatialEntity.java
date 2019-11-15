package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;
import java.sql.Timestamp;

public class SpatialEntity extends Entity{
    private int object_id;
    private JGeometry object;
    private String title;
    private String layer;
    private String type;
    private Number oid;
    private Timestamp vfrom;
    private Timestamp vto;

    public SpatialEntity(int object_id, JGeometry object, String title, String layer, String type, Number oid, Timestamp vfrom, Timestamp vto) {
        this.object_id = object_id;
        this.object = object;
        this.title = title;
        this.layer = layer;
        this.type = type;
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

    public JGeometry getObject() {
        return object;
    }

    public void setObject(JGeometry object) {
        this.object = object;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLayer() {
        return layer;
    }

    public void setLayer(String layer) {
        this.layer = layer;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Number getOid() {
        return oid;
    }

    public void setOid(Number oid) {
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
}
