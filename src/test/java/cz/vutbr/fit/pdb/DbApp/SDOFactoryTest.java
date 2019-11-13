package cz.vutbr.fit.pdb.DbApp;

import cz.vutbr.fit.pdb.DbApp.model.SDOFactory;
import org.junit.*;
import oracle.spatial.geometry.JGeometry;

import javax.crypto.Cipher;
import java.util.ArrayList;
import java.util.List;

import static cz.vutbr.fit.pdb.DbApp.model.SDOFactory.shapes;

/**
 * Unit test for simple App.
 */
public class SDOFactoryTest
{
    static SDOFactory gen = null;
    static List lst = null;
    @BeforeClass
    public static void setUp() {
        gen = new SDOFactory();

        lst = new ArrayList();
        lst.add(new JGeometry.Point(0,1));
        lst.add(new JGeometry.Point(0,2));
        lst.add(new JGeometry.Point(2,2));
        lst.add(new JGeometry.Point(2,1));
        lst.add(new JGeometry.Point(0,1));
    }


    @Test
    public void testPoint() {

        JGeometry p = gen.getShape(lst, shapes.POINT);
        System.out.println(p.toStringFull());
    }

    @Test
    public void testPolygon() {

        JGeometry p = gen.getShape(lst, shapes.POLYGON);
        System.out.println(p.toStringFull());
    }

    @Test
    public void testCircle() {

        JGeometry p = gen.getShape(lst, shapes.CIRCLE);
        System.out.println(p.toStringFull());
    }
}