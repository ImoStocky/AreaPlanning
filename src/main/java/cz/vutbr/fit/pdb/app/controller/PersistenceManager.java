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
 * Temporal entities use temporal versions insert/update/delete when validtime is set, otherwise plain versions are used
 * insert uses now and future values for validity
 * update does not change validity values
 * delete terminates validity of object setting vto to now
 * Non temporal enities do not rely on "time" version
 *
 * When some component needs to do any operation when list changes, like redraw recalculate it can register on change
 * listener to one of ObservableLists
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

    /**
     * Set lists for each typ of object
     */
    public PersistenceManager() {
        shapes=FXCollections.observableArrayList();
        owners=FXCollections.observableArrayList();
        ownerships=FXCollections.observableArrayList();
        images=FXCollections.observableArrayList();
    }

    /**
     * Prepare connecton and retireve objects from DB
     */
    public void initialize()  {
        try {
            setConnection(DBConnection.getInstance());
        } catch (SQLException e) {
            ;
        }

        pullAll();
    }

    /**
     * Single point to set connection for entitiy methods and other operations persistence manager do
     * also allows to reconnect if needed
     * @param conn ActiveDatabase connection to use for Entities
     */
    public void setConnection(Connection conn) {
        this.conn = conn;
        Entity.setConnection(conn);
    }

    /**
     * Call sync on changed objects of provided list of Entities
     * Intended use is to update one type at the time - no mixed lists
     * result should be casted to list of type provided
     * @param objs List of entities to sync
     * @return List of entities with new/dirty flags set to false, deleted items are removed
     */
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

    /**
     * Same as push but constrained to use with temporal entities only. Temporal synch is done
     * Validity is set according to by vts vte members, these are set from filter controller and roughly represents
     * validtime period mode, when setting in validtime mode validity data in past can be altered or deleted
     * @apiNote it is not guaranteed that list will represent proper state from DB best idea is to just pull new objects
     * after push
     * @param objs List of temporal entities to sync
     * @return List of temporal entities without removed
     */
    public List<? extends TemporalEntity> pushT(List<? extends TemporalEntity> objs) {
        Timestamp vts = this.vts;
        Timestamp vte = this.vte;
        if (this.vts==null) {
            vts = AppController.getNow(); //If interval of validity is not set it to [now, future]
            vte = AppController.getFuture();
        }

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

    /**
     * A wrapper for
     * select * from table
     * for normal entities or
     * vaildtime now select * from table
     * for temporal entities
     *
     * When pulling temporal entities it appends condition to query which is equivalent to WHERE now() BETWEEN vfrom, vto
     * roughly speaking, selects only rows valid in present time
     * @param typeToPull instance of entity of type to pull
     * @return list of required entities valid now
     */
    public List<? extends Entity> pull(Entity typeToPull) {
        return typeToPull.select();
    }

    /**
     * A wrapper for validtime select
     * validtime period [vfrom, vto) select * from teporal_table
     * @param typeToPull instance of temporal entity of type to pull
     * @return list of entities which validity interavl overlaps with provided period
     */
    public List<? extends TemporalEntity> pullT(TemporalEntity typeToPull) {
        if (vts==null) {
            return typeToPull.tSelect(appController.getNow(),appController.getVte()); //Limit validity to instant if no interval is set
        }
        return typeToPull.tSelect(vts,vte);
    }

    /*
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
    */

    /**
     * A tesing function which allows to load shapes from plain text files
     * form o file is following
     * <File>-><Lines>
     * <Lines>-><Line>\n<Lines>
     * <Line>-><int - values 0 or 1>' '<Doubles>
     * <Doubles>-><double - x coord>' '<double - y coord>' '<Doubles>
     * @param str path to resource
     * @return list of shapes interpreted by type value, each saved in ObjectEntity instance
     * @throws IOException when file is not found
     */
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

    /**
     * Connect filter handle from filterController
     * @param filter Observable list of enums with types of ObjectEntities which should be displayed
     */
    public void setTypeFilterArray(ObservableList<ObjectEntity.ObjectType> filter) {
        objectsTypeFilter = filter;

        filter.addListener(new ListChangeListener<ObjectEntity.ObjectType>() {
            @Override
            public void onChanged(Change<? extends ObjectEntity.ObjectType> c) {
                shapes.clear();
                //if (vts==null) {
                //    shapes.setAll((List<ObjectEntity>)pull(new ObjectEntity(null)));
                //} else {
                    shapes.setAll((List<ObjectEntity>) pullT(new ObjectEntity(null)));
                //}
                if (objectsTypeFilter != null) {
                    if (objectsTypeFilter.size() != ObjectEntity.ObjectType.values().length) {
                        shapes.removeIf(b->!objectsTypeFilter.contains(b.getObject_type()));
                    }
                }
            }
        });

        shapes.setAll((List<ObjectEntity>) pullT(new ObjectEntity(null)));
    }

     public List<ObjectEntity> getShapes() {
        return shapes;
    }

    /**
     * Use this if you want register change listener from some other controller
     * @return
     */
    public ObservableList<ObjectEntity> getObservableShapes() {
        return shapes;
    }

    /**
     * Convenience function to set validity period for pull and push operations
     * @param validtime instant at which entities should be valid
     * @param reload True if you wish to reload entities
     */
    public void setValidTime(Timestamp validtime, boolean reload) {
        setValidInterval(validtime, validtime, true);
    }

    /**
     * Convenience function to set validity period for pull and push operations
     * @param vts start of interval including
     * @param vte end of interval excluding
     * @param reload True if you wish to reload entities
     */
    public void setValidInterval(Timestamp vts, Timestamp vte, boolean reload) {
        this.vts = vts;
        this.vte = vte;
        if (reload) {
            pullAllTemporal();
        }
    }

    /**
     * Convenience func to pull all valid in validtime period temporal entities from temporal tables
     */
    public void pullAllTemporal() {
        shapes.clear();
        ownerships.clear();

        //if (vts==null) {
        //    shapes.setAll((List<ObjectEntity>)pull(new ObjectEntity(null)));
        //    ownerships.setAll((List<Ownership>)pull(new Ownership(0,0,null,null)));
        //} else {
            shapes.setAll((List<ObjectEntity>) pullT(new ObjectEntity(null)));
            ownerships.setAll((List<Ownership>) pullT(new Ownership(0,0,null,null)));
        //}
    }

    /**
     * Convenience func to pull all entities from db tables
     */
    public void pullAll() {
        pullAllTemporal();
        owners.clear();
        owners.setAll((List<Owner>)pull(new Owner(null,null,null)));
    }

    /**
     * Function to use after change of validtime period
     */
    public void pushAllTemporal() {
        //if (vts==null) {
            pushT(shapes);
            pushT(ownerships);
        //} else {
        //    push(shapes);
        //    push(ownerships);
        //}
        pullAllTemporal();
    }

    /**
     * Call to synchronize changes done to all loaded objects
     * @see pushT() to find out how temporal entitied are dealt with
     */
    public void pushAll() {
        pushAllTemporal();

        push(owners);
        owners.clear();
        owners.setAll((List<Owner>)pull(new Owner(null,null,null)));
    }

    /**
     * Function to connect manager into application
     * Call after appController instance is ready
     * @param appController
     */
    public void setAppController(AppController appController) {
        this.appController = appController;
        initialize();
    }

    /**
     * Convenience func to notify about attempt to reconnect
     */
    public void reconnect() {
        try {
            setConnection(DBConnection.reconnect());
            appController.setTextOutputField("Reconnect ok.");
        } catch (SQLException e) {
            appController.setTextOutputField("Reconnect failed! "+e.getMessage());
        }
    }
}
