package cz.vutbr.fit.pdb.app.model;

import oracle.spatial.geometry.JGeometry;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * @author Imrich Štoffa
 * Abstract class representing table record with shape
 */
public abstract class SpatialEntity extends TemporalEntity {

    protected JGeometry shape;

    public JGeometry getShape() {
        return this.shape;
    }
    public void setShape(JGeometry shape){
        setDirty(true);
        this.shape = shape;
    }

    public static JGeometry translate(JGeometry region, double x, double y) {
        try {
            return region.affineTransforms(
                    true, x, y, 0,
                    false, null, 0, 0, 0,
                    false, null, null, 0, 0,
                    false, 0, 0, 0, 0, 0, 0,
                    false, null, null, 0,
                    false, null, null);
        } catch (java.lang.Exception eq) {
            System.err.println("Region failed to transform" + eq.getMessage());
        }
        return region;
    }

    public JGeometry translate(double x, double y) {
        this.shape = translate(this.shape, x, y);
        setDirty(true);
        return this.shape;
    }

    public double area() {
        try {
            return getShape().area(0.1);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        return -1;
    }

    public double length() {
        try (PreparedStatement ps = conn.prepareStatement("SELECT SDO_GEOM.SDO_LENGTH(?) FROM dual")) {
            ps.setObject(1, JGeometry.storeJS(conn, getShape()));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) {
                return rs.getDouble(1);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        return -1;
    }


}
