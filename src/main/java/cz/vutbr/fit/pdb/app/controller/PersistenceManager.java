package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.*;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableArray;
import javafx.collections.ObservableList;
import oracle.spatial.geometry.JGeometry;

import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.*;

public class PersistenceManager {

    AppController appController;
    List<ObjectEntity.ObjectType> objectsTypeFilter;
    JGeometry objectsShapeFilter;
    Timestamp validtime = null;
    Timestamp vto = null;

    ObservableList<ObjectEntity> shapes;
    ObservableList<Owner> owners;
    ObservableList<Ownership> ownerships;
    ObservableList<ImageEntity> images;

    Connection conn;


    public PersistenceManager() {
        shapes=FXCollections.observableArrayList();
        owners=FXCollections.observableArrayList();
        ownerships=FXCollections.observableArrayList();
        images=FXCollections.observableArrayList();
    }

    public void initialize()  {
        try {
            setConnection(DBConnection.getInstance());
        } catch (SQLException e) {
            ;
        }

        pullAll();
    }


    public void setConnection(Connection conn) {
        this.conn = conn;
        Entity.setConnection(conn);
    }

    //Dunno what to do here
    public List<? extends Entity> push(List<? extends Entity> objs) {

        for (Entity e:objs) {
            if (e.isDeleted()){
                e.delete();
                objs.remove(e);
            } else if (e.isNew()) {
                e.insert();
            } else if (e.isDirty()) {
                e.update();
            }
        }
        return objs;
    }


    public List<? extends Entity> pull(Entity typeToPull) {
        return typeToPull.select();
    }

    public List<ImageEntity> pull(ImageEntity typeToPull) {
        return typeToPull.select();
    }

    public List<Owner> pull(Owner typeToPull) {
        return typeToPull.select();
    }

    public List<Ownership> pull(Ownership typeToPull) {

        List<Ownership> ownerships;
        if (validtime == null) { //There is no value to set for termporal select
            ownerships = typeToPull.select();
        } else {
            ownerships = typeToPull.tSelect(validtime, vto);
        }

        return ownerships;
    }

    public List<ObjectEntity> pull(ObjectEntity typeToPull) {

        List<ObjectEntity> shapes;
        if (validtime == null) { //There is no value to set for termporal select
            shapes = typeToPull.select();
        } else {
            shapes = typeToPull.tSelect(validtime, vto);
        }

        if (objectsTypeFilter != null) {
            if (objectsTypeFilter.size() != ObjectEntity.ObjectType.values().length) {
                shapes.removeIf(b->!objectsTypeFilter.contains(b.getObject_type()));
            }
        }
        return shapes;
    }


    //For testing purposes
    public List<ObjectEntity> loadShapesFromFile(String str) throws IOException {

        List shapes = new ArrayList<ObjectEntity>();

        FileReader input = new FileReader(getClass().getClassLoader().getResource(str).getFile());
        BufferedReader br = new BufferedReader(input);

        String line = br.readLine();

        while (line != null) {
            Scanner in = new Scanner(line).useDelimiter(",\\s+").useLocale(Locale.ENGLISH);

            List pts = new ArrayList<Point2D>();
            int type = in.nextInt();
            while (in.hasNextFloat()) {
                double x = in.nextDouble();
                double y = in.nextDouble();
                pts.add(new Point2D.Double(x, y));
            }
            SDOFactory.sdoShape sType;
            switch(type){
                default:
                case 0:
                    sType= SDOFactory.sdoShape.POLYGON;
                    break;
                case 1:
                    sType= SDOFactory.sdoShape.LINES;
                    break;
            }
            shapes.add(new ObjectEntity(SDOFactory.pointsTojGeometry(pts, sType)));
            line = br.readLine();
        }
        br.close();

        return shapes;
    }

    public void sync() {
        if (shapes.isEmpty()) {
            shapes.setAll(pull(new ObjectEntity(null)));
        } else {
            push(shapes);
        }
    }

    public void setTypeFilterArray(ObservableList<ObjectEntity.ObjectType> filter) {
        objectsTypeFilter = filter;

        filter.addListener(new ListChangeListener<ObjectEntity.ObjectType>() {
            @Override
            public void onChanged(Change<? extends ObjectEntity.ObjectType> c) {
                shapes.clear();
                shapes.setAll(pull(new ObjectEntity(null)));
            }
        });

        shapes.setAll(pull(new ObjectEntity(null)));
    }

    public List<ObjectEntity> getShapes() {
        return shapes;
    }

    public ObservableList<ObjectEntity> getObservableShapes() {
        return shapes;
    }

    public void setValidTime(Timestamp validtime, boolean reload) {
        setValidInterval(validtime, validtime, true);
    }

    public void setValidInterval(Timestamp vts, Timestamp vte, boolean reload) {
        this.validtime = vts;
        if (vte == null) {
            this.vto = appController.getFuture();
        }
        if (reload) {
            pullAllTemporal();
        }
    }

    public void pullAllTemporal() {
        shapes.clear();
        shapes.setAll(pull(new ObjectEntity(null)));

        ownerships.clear();
        ownerships.setAll(pull(new Ownership(0,0,null,null)));
        //TODO pull rest temporal
    }

    public void pullAll() {
        pullAllTemporal();
        //TODO pull rest
    }

    public void setAppController(AppController appController) {
        this.appController = appController;
        initialize();
    }

    public void reconnect() {
        try {
            setConnection(DBConnection.reconnect());
            appController.setTextOutputField("Reconnect ok.");
        } catch (SQLException e) {
            appController.setTextOutputField("Reconnect failed! "+e.getMessage());
        }
    }
}
