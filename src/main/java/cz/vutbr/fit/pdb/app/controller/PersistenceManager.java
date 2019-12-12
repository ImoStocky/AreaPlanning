package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.*;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import oracle.spatial.geometry.JGeometry;

import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Timestamp;
import java.util.*;

public class PersistenceManager {

    List<ObjectEntity.ObjectType> objectsTypeFilter;
    JGeometry objectsShapeFilter;
    Timestamp validtime;
    Timestamp vfrom;
    Timestamp vto;

    ObservableList<ObjectEntity> shapes;
    ObservableList<Owner> owners;
    ObservableList<Ownership> ownerships;
    ObservableList<ImageEntity> images;

    Connection conn;

    public void setConnection(Connection conn) {
        this.conn = conn;
        Entity.setConnection(conn);
    }

    //Dunno what to do here
    public List<? extends Entity> push(List<? extends Entity> objs) {

        for(Entity e:objs) {
            if (e.isDeleted()){
                e.delete();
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
        return typeToPull.select();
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
            SDOFactory.sdoShape stype;
            switch(type){
                default:
                case 0:
                    stype= SDOFactory.sdoShape.POLYGON;
                    break;
                case 1:
                    stype= SDOFactory.sdoShape.LINES;
                    break;
            }
            shapes.add(new ObjectEntity(SDOFactory.pointsTojGeometry(pts, stype)));
            line = br.readLine();
        }
        br.close();

        return shapes;
    }

    public void sync() {
        if (shapes == null) {

        }
    }

}
