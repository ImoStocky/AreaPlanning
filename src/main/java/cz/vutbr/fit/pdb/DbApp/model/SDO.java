package cz.vutbr.fit.pdb.DbApp.model;

import oracle.spatial.geometry.JGeometry;
import javafx.util.Pair;
import java.util.ArrayList;

public class SDO {
    JGeometry obj;
    public enum shape{
        POINT, LINE, CIRCLE, RECTANGLE, POLYGON
    }

    public SDO(ArrayList<JGeometry.Point> points, shape type) {

    }

}
