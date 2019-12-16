package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static java.lang.Math.*;

/**
 * Factory pattern
 * Converts array of points to sdo object
 * Converts jgeometries to java shapes for drawing
 * Allows for editing of shapes
 * @author Imrich Štoffa
 * Some code it taken from PDB labs
 */
public class SDOFactory {
    private static final int DIM = 2;
    private static final int SRID = 0;

    public enum sdoShape {
        POINT, MPOINT, LINES, MLINES, CIRCLE, RECT, POLYGON, MPOLYGON
    }


    public static JGeometry pointsTojGeometry(double[] pts, sdoShape type) {

        List<Point2D> lst = new ArrayList<Point2D>();
        for (int x = 0; x < pts.length; x+=2) {
            lst.add(new Point2D.Double(pts[x],pts[x+1]));
        }
        return pointsTojGeometry(lst, type);
    }

    public static JGeometry pointsTojGeometry(List<Point2D> pts, sdoShape type) {

        double[] co = null;
        List<double[]> objs = null;
        List<Point2D> lines = null;

        switch (type) {

        case POINT:
            return JGeometry.createPoint(toFlatArray(pts.subList(0,1)), DIM, SRID);

        case RECT:
            co = toFlatArray(pts);
            return new JGeometry(co[0], co[1], co[2], co[3], SRID);

        case MPOINT:
            objs=new LinkedList<double[]>();
            for (Point2D pt: pts) {
                objs.add(new double[]{pt.getX(),pt.getY()});
            }
            return JGeometry.createMultiPoint(objs.toArray(), DIM, SRID);

        case LINES:
            return JGeometry.createLinearLineString(toFlatArray(pts), DIM, SRID);

        case MLINES:
            objs=new LinkedList<double[]>();
            lines=new LinkedList<Point2D>();
            for (Point2D pt: pts) {
                if (lines.isEmpty()) {
                    lines.add(pt);
                } else if (lines.contains(pt)) {
                    //lines.add(pt);
                    //lines= lines.subList(0,(int)ceil(lines.size()/2.0));
                    if (lines.size() > 1) {
                        objs.add(toFlatArray(lines));
                    }
                    lines = new LinkedList<Point2D>();
                    //lines.add(pt);
                }
                else {
                    lines.add(pt);
                }
            }
            if (lines.size()>1) {
                objs.add(toFlatArray(lines));
            }
            JGeometry tmp = JGeometry.createLinearMultiLineString(objs.toArray(),DIM,SRID);
            return tmp;

            case POLYGON:
                return JGeometry.createLinearPolygon(toFlatArray(pts), DIM, SRID);

        case MPOLYGON:
            objs=new LinkedList<double[]>();
            lines=new LinkedList<Point2D>();
            for (Point2D pt: pts) {
                if (lines.isEmpty()) {
                    lines.add(pt);
                } else if (lines.contains(pt)) {
                    lines.add(lines.get(0));
                    if (lines.size() > 2) {
                        objs.add(toFlatArray(lines));
                    }
                    lines = new LinkedList<Point2D>();
                } else {
                    lines.add(pt);
                }
            }
            if (lines.size()>2) {
                objs.add(toFlatArray(lines));
            }
            tmp = JGeometry.createLinearPolygon(objs.toArray(),DIM,SRID);
                return tmp;

            case CIRCLE:
                co = toFlatArray(pts);
                return JGeometry.createCircle(co[0], co[1], sqrt(pow(co[0]-co[2],2)+pow(co[1]-co[3],2)), SRID);

        }

        return null;
    }

    public static sdoShape whatShape(JGeometry shape) {
        int JGType = shape.getType();
        switch (JGType) {
            case JGeometry.GTYPE_POINT:
                return sdoShape.POINT;

            case JGeometry.GTYPE_CURVE:
                return sdoShape.LINES;

            case JGeometry.GTYPE_MULTICURVE:
                return sdoShape.MLINES;

            case JGeometry.GTYPE_POLYGON:
                if (shape.isCircle()){
                    return sdoShape.CIRCLE;
                }
                if (shape.isRectangle()) {
                    return sdoShape.RECT;
                }
                return sdoShape.POLYGON;

            case JGeometry.GTYPE_MULTIPOLYGON:
                return sdoShape.MPOLYGON;

            default:
            case JGeometry.GTYPE_MULTIPOINT:
                return sdoShape.MPOINT;
        }
    }
    /**
     * Point list to array of coordinates, [x0,y0,x1,y1,...,xn,yn]
     */
    private static double[] toFlatArray(List<Point2D> lst) {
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
            return jGeometry.createShape();

        case JGeometry.GTYPE_MULTICURVE:
            Shape tmp = jGeometry.createShape();
            return tmp;
        case JGeometry.GTYPE_COLLECTION:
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

    //should probably be inside sdo factory of shape specific object as methods
    public static List<ObjectEntity> explodeShape(ObjectEntity shape) {

        //toEdit = new Pair(editing, shapes.get(editing));
        List editLayer = new LinkedList<ObjectEntity>();
        double[] pts = shape.getShape().getOrdinatesArray(); //TODO:Bad thing to do? Yes it is
        List tmp = new ArrayList<Point2D>();
        for (int idx = 0; idx < pts.length-1; idx+=2) {
            tmp.clear();
            tmp.add(new Point2D.Double(pts[idx],pts[idx+1]));
            ObjectEntity obj = new ObjectEntity(SDOFactory.pointsTojGeometry(tmp, SDOFactory.sdoShape.POINT));
            obj.setObject_type(shape.getObject_type());
            editLayer.add(obj);
        }
        return editLayer;
    }

    public static JGeometry assembleShape(List<ObjectEntity> shapes, JGeometry original) {
        List tmp = new ArrayList<Point2D>();
        for (ObjectEntity pt:shapes) {
            if (pt.getShape().getType() == JGeometry.GTYPE_POINT) {
                tmp.add(pt.getShape().getJavaPoint());
            }
        }
        //TODO: make better mapping of JGType to sdoShapes or make new translation function which can handle \
        // all the things that JGeometry to shape can convet
        JGeometry obj = SDOFactory.pointsTojGeometry(tmp, SDOFactory.whatShape(original));
        return obj;
    }

}

