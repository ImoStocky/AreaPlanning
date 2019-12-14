package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.*;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import oracle.spatial.geometry.JGeometry;

import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;

/**
 * @author Imrich Stoffa
 * This component is supposed to be single point for upstream of data from application. All data changing should happen
 * through here using insert/update/delete commanded by marks in Event elements.
 * This component holds list of each entity/table from database and other components should just filter out sublists if
 * working with whole set as bulk.
 * Ideally pushAll commits changes
 * Temporal entities use temporal versions insert/update/delete
 */
public class PersistenceManager {

    AppController appController;
    List<ObjectEntity.ObjectType> objectsTypeFilter;
    JGeometry objectsShapeFilter;
    Timestamp vts = null;
    Timestamp vte = null;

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

    public List<? extends TemporalEntity> pushT(List<? extends TemporalEntity> objs) {

        for (TemporalEntity e:objs) {
            if (e.isDeleted()){
                e.tDelete(vts, vte);
                objs.remove(e);
            } else if (e.isNew()) {
                e.tInsert(vts, vte);
            } else if (e.isDirty()) {
                e.tUpdate(vts, vte);
            }
        }
        return objs;
    }

    public List<? extends Entity> pull(Entity typeToPull) {
        return typeToPull.select();
    }

    public List<? extends TemporalEntity> pullT(TemporalEntity typeToPull) {
        return typeToPull.tSelect(vts,vte);
    }


    public List<ImageEntity> pull(ImageEntity typeToPull) {
        return typeToPull.select();
    }

    public List<Owner> pull(Owner typeToPull) {
        return typeToPull.select();
    }

    public List<Ownership> pull(Ownership typeToPull) {

        List<Ownership> ownerships;
        if (vts == null) { //There is no value to set for termporal select
            ownerships = typeToPull.select();
        } else {
            ownerships = typeToPull.tSelect(vts, vte);
        }

        return ownerships;
    }

    public List<ObjectEntity> pull(ObjectEntity typeToPull) {

        List<ObjectEntity> shapes;
        if (vts == null) { //There is no value to set for termporal select
            shapes = typeToPull.select();
        } else {
            shapes = typeToPull.tSelect(vts, vte);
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

    public void setTypeFilterArray(ObservableList<ObjectEntity.ObjectType> filter) {
        objectsTypeFilter = filter;

        filter.addListener(new ListChangeListener<ObjectEntity.ObjectType>() {
            @Override
            public void onChanged(Change<? extends ObjectEntity.ObjectType> c) {
                shapes.clear();
                if (vts==null) {
                    shapes.setAll(pull(new ObjectEntity(null)));
                } else {
                    shapes.setAll((List<ObjectEntity>) pullT(new ObjectEntity(null)));
                }
                if (objectsTypeFilter != null) {
                    if (objectsTypeFilter.size() != ObjectEntity.ObjectType.values().length) {
                        shapes.removeIf(b->!objectsTypeFilter.contains(b.getObject_type()));
                    }
                }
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
        this.vts = vts;
        this.vte = vte;
        if (reload) {
            pullAllTemporal();
        }
    }

    public void pullAllTemporal() {
        shapes.clear();
        ownerships.clear();

        if (vts==null) {
            shapes.setAll(pull(new ObjectEntity(null)));
            ownerships.setAll(pull(new Ownership(0,0,null,null)));
        } else {
            shapes.setAll((List<ObjectEntity>) pullT(new ObjectEntity(null)));
            ownerships.setAll((List<Ownership>) pullT(new Ownership(0,0,null,null)));
        }
    }

    public void pullAll() {
        pullAllTemporal();
        owners.clear();
        owners.setAll(pull(new Owner(null,null,null)));
    }

    public void pushAllTemporal() {
        if (vts==null) {
            pushT(shapes);
            pushT(ownerships);
        } else {
            push(shapes);
            push(ownerships);
        }
        pullAllTemporal();
    }

    public void pushAll() {
        pushAllTemporal();

        push(owners);
        owners.clear();
        owners.setAll(pull(new Owner(null,null,null)));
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
