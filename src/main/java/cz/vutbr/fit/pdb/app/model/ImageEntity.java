package cz.vutbr.fit.pdb.app.model;
import oracle.jdbc.pool.OracleDataSource;
import java.sql.*;
import oracle.jdbc.*;
import oracle.ord.im.*;
import java.io.IOException;

public class ImageEntity extends Entity {
    private int image_id;
    private OrdImage photo;
    private String title;
    private Timestamp taken;
    private int object_fk;

    public ImageEntity(int image_id, OrdImage photo, String title, Timestamp taken, int object_fk) {
        this.image_id = image_id;
        this.photo = photo;
        this.title = title;
        this.taken = taken;
        this.object_fk = object_fk;
    }

    public int getImage_id() {
        return image_id;
    }

    public void setImage_id(int image_id) {
        this.image_id = image_id;
    }

    public OrdImage getPhoto() {
        return photo;
    }

    public void setPhoto(OrdImage photo) {
        this.photo = photo;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Timestamp getTaken() {
        return taken;
    }

    public void setTaken(Timestamp taken) {
        this.taken = taken;
    }

    public int getObject_fk() {
        return object_fk;
    }

    public void setObject_fk(int object_fk) {
        this.object_fk = object_fk;
    }
}
