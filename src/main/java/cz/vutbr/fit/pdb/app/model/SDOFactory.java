package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.pow;
import static java.lang.Math.sqrt;

/**
 * Factory pattern
 * Converts array of points to sdo object
 * @author xstoff02
 */
public class SDOFactory {
    private static final int DIM = 2;
    private static final int SRID = 0;

    public enum shapes{
        POINT, LINESTRING, CIRCLE, RECTANGLE, POLYGON
    }

    public static JGeometry pointsTojGeometry(List pts, shapes type) {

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

    /**
     * Point list to array of coordinates, [x0,y0,x1,y1,...,xn,yn]
     */
    private static double[] toArray(List<Point2D> lst) {
        double[] arr = new double[lst.size()*DIM];
        for (int i = 0; i < lst.size(); i++) {
            arr[i*DIM] = lst.get(i).getX();
            arr[i*DIM+1] = lst.get(i).getY();
        }
        return arr;
    }

    /**
     * Make a Shape object from a JGeometry object (the Java representation of
     * SDO_GEOMETRY data). The Shape objects are drawable into Java GUI.
     *
     * @param jGeometry the JGeometry object as an input
     * @return the Shape object corresponding to the input JGeometry object
     * @throws JGeometryToShapeException if cannot make the Shape object from the
     *                                       JGeometry object
     */
    public static Shape jGeometryToShape(JGeometry jGeometry) throws JGeometryToShapeException {
        // check a type of JGeometry object
        switch (jGeometry.getType()) {
        // return a shape for non-points
        case JGeometry.GTYPE_CURVE:
        case JGeometry.GTYPE_POLYGON:
        case JGeometry.GTYPE_COLLECTION:
        case JGeometry.GTYPE_MULTICURVE:
        case JGeometry.GTYPE_MULTIPOLYGON:
            return jGeometry.createShape();
        // return a rectangular "point" for a point (centered over the point location with unit dimensions)
        case JGeometry.GTYPE_POINT:
            return point2dToShape(jGeometry.getJavaPoint());
        // return an area of rectangular "points" for all points (each centered over the points location with unit dimensions)
        case JGeometry.GTYPE_MULTIPOINT:
            final Area area = new Area();
            for (Point2D point2D : jGeometry.getJavaPoints()) {
                area.add(new Area(point2dToShape(point2D)));
            }
            return area;
        }
        // it is something else (we do not know how to convert)
        throw new JGeometryToShapeException();
    }

    /**
     * Create a rectangular "point" for a given point.
     *
     * @param point2D a point
     * @return a rectangular shape centered over the point location with unit dimensions
     */
    public static Shape point2dToShape(Point2D point2D) {
        float ptSize = 5;
        return new Rectangle2D.Double(point2D.getX() -ptSize/2 , point2D.getY() -ptSize/2, ptSize, ptSize);
    }

    /**
     * Exception when converting a JGeometry object to a Shape object.
     */
    public static class JGeometryToShapeException extends Exception {
        // nothing to extend
    }

    public static List<JGeometry> explodejGeometry(JGeometry shape) {
        //Here
        return new ArrayList<JGeometry>();
    }

    public static JGeometry assemlbejGeometry(List<JGeometry> shape) {
        return null;
    }
}

