package cz.vutbr.fit.pdb.DbApp.model;

import oracle.spatial.geometry.JGeometry;
import javafx.util.Pair;
import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.pow;
import static java.lang.Math.sqrt;

/**
 * Factory pattern
 * Converts array of points to sdo object
 * @author mmarus and others
 */
public class SDOFactory {
    private static final int DIM = 2;
    private static final int SRID = 0;

    public enum shapes{
        POINT, LINESTRING, CIRCLE, RECTANGLE, POLYGON
    }

    public JGeometry getShape(List pts, shapes type) {

        double[] co = null;

        switch (type) {

        case POINT:
            return JGeometry.createPoint(toArray(pts.subList(0,1)), DIM, SRID);

        case LINESTRING:
            return JGeometry.createLinearLineString(toArray(pts), DIM, SRID);

        case RECTANGLE:
             co = toArray(pts);
            //needs guarding against reverse order of points
            return new JGeometry(co[0], co[1], co[2], co[3], SRID);

        case POLYGON:
            return JGeometry.createLinearPolygon(toArray(pts), DIM, SRID);

        case CIRCLE:
            co = toArray(pts);
            return JGeometry.createCircle(co[0], co[1], sqrt(pow(co[0]-co[2],2)+pow(co[1]-co[3],2)), SRID);
        }
        return null;
    }

    //Point list to array of coordinates, [x0,y0,x1,y1,...,xn,yn]
    private double[] toArray(List<JGeometry.Point> lst) {
        double[] arr = new double[lst.size()*DIM];
        for (int i = 0; i < lst.size(); i+=2) {
            arr[i] = lst.get(i).getX();
            arr[i+1] = lst.get(i).getY();
        }
        return arr;
    }
}

