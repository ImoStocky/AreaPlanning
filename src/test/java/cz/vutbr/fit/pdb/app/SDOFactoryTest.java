package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.model.SDOFactory;
import junit.framework.TestCase;
import org.junit.*;
import oracle.spatial.geometry.JGeometry;

import java.awt.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static cz.vutbr.fit.pdb.app.model.SDOFactory.sdoShape;

import javafx.scene.Scene;

/**
 * Unit test for simple App.
 */
public class SDOFactoryTest extends TestCase
{
    static SDOFactory gen = null;
    static List lst = null;

    @Override
    @BeforeClass
    public void setUp() {
        gen = new SDOFactory();

        lst = new ArrayList();
        lst.add(new Point2D.Double(200,200));
        lst.add(new Point2D.Double(300,300));
        lst.add(new Point2D.Double(400,400));
        lst.add(new Point2D.Double(400,200));
        lst.add(new Point2D.Double(200,200));
    }


    //TODO: Dalo by sa prepisat do jednej funkcie
    @Test
    public void testPoint() {

        JGeometry p = gen.pointsTojGeometry(lst, sdoShape.POINT);
        System.out.println(p.toStringFull());

    }

    @Test
    public void testPolygon() {

        JGeometry p = gen.pointsTojGeometry(lst, sdoShape.POLYGON);
        System.out.println(p.toStringFull());
    }

    @Test
    public void testCircle() {

        JGeometry p = gen.pointsTojGeometry(lst, sdoShape.CIRCLE);
        System.out.println(p.toStringFull());
        Shape shp=p.createDoubleShape();

    }

    public void testDraw(Scene scene) {
        JGeometry p = gen.pointsTojGeometry(lst, sdoShape.CIRCLE);
        System.out.println(p.toStringFull());
        Shape shp=p.createDoubleShape();
    }

}