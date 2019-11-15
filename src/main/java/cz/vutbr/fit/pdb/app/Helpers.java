package cz.vutbr.fit.pdb.DbApp;

import oracle.spatial.geometry.JGeometry;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

public class Helpers {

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
        return new Rectangle2D.Double(point2D.getX() - 0.5, point2D.getY() - 0.5, 1, 1);
    }

    /**
     * Exception when converting a JGeometry object to a Shape object.
     */
    public static class JGeometryToShapeException extends Exception {
        // nothing to extend
    }
}
