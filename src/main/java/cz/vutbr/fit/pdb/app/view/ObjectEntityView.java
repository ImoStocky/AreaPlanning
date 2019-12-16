package cz.vutbr.fit.pdb.app.view;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

import javax.management.openmbean.SimpleType;

/**
 * View class of ObjectEntity for cell factory for purposes of showing results of spatial queries in table element of gui
 */
public class ObjectEntityView {

    private final SimpleIntegerProperty id;
    private final SimpleStringProperty title;
    private final SimpleStringProperty type;

    public String getTitle() {
        return title.get();
    }

    public void setTitle(String title) {
        this.title.set(title);
    }

    public String getType() {
        return type.get();
    }

    public void setType(String type) {
        this.type.set(type);
    }

    public int getId() {
        return id.get();
    }

    public void setId(int id) {
        this.id.set(id);
    }

    public ObjectEntityView(ObjectEntity o) {
        this.id = new SimpleIntegerProperty(o.getId());
        this.title = new SimpleStringProperty(o.getTitle());
        this.type = new SimpleStringProperty(o.getObject_type().text);
    }

    public ObjectEntityView(int id, String title, String type) {
        this.id = new SimpleIntegerProperty(id);
        this.title = new SimpleStringProperty(title);
        this.type = new SimpleStringProperty(type);
    }
}
