package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;
import java.sql.Timestamp;

public class ObjectEntity extends Entity{
    private int object_id;
    private JGeometry shape;
    private String title;
    private String object_type;
    private Number oid;
    private Timestamp vfrom;
    private Timestamp vto;

    public ObjectEntity(int object_id, JGeometry shape, String title, String layer, String object_type, Number oid, Timestamp vfrom, Timestamp vto) {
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

    public String getObject_type() {
        return object_type;
    }

    public void setObject_type(String object_type) {
        this.object_type = object_type;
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
