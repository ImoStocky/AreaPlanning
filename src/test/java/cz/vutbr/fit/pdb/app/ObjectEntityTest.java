package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import oracle.spatial.geometry.JGeometry;

import java.awt.*;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;

import cz.vutbr.fit.pdb.app.model.ImageEntity;
import oracle.jdbc.pool.OracleDataSource;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.ArrayList;
import junit.framework.TestCase;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertThat;
import static org.hamcrest.CoreMatchers.instanceOf;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Unit test for simple App.
 */
public class ObjectEntityTest
        extends TestCase {
    private OracleDataSource ods;
    private String filename = "dbsource/points.csv";
    @Override
    @BeforeClass
    public void setUp() throws Exception {
        // create a OracleDataSource instance
        ods = new OracleDataSource();
        ods.setURL("jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb");
        ods.setUser("xlipja01");
        ods.setPassword("fitpdb");

        // connect to the database
        assertThat(ods.getConnection(), instanceOf(Connection.class));

    }

    @Test
    public void testObjectEntity() throws Exception {

        ArrayList<JGeometry> shapes = new ArrayList<JGeometry>();
        FileReader input = new FileReader(getClass().getClassLoader().getResource(filename).getFile());
        BufferedReader br = new BufferedReader(input);

        String line = br.readLine();
        while (line != null) {
            Scanner in = new Scanner(line).useDelimiter(",\\s+").useLocale(Locale.ENGLISH);

            List pts = new ArrayList<JGeometry.Point>();
            while (in.hasNextFloat()) {
                double x = in.nextDouble();
                double y = in.nextDouble();
                pts.add(new JGeometry.Point(x, y));
            }
            shapes.add(SDOFactory.pointsTojGeometry(pts, SDOFactory.shapes.POLYGON));
            line = br.readLine();
        }
        br.close();
        /**************************************************/

        try (Connection conn = ods.getConnection()) {
            ArrayList<ObjectEntity> objectEntities = new ArrayList<ObjectEntity>();
            for (int i = 1; i <= 10; i++) {

                objectEntities.add(new ObjectEntity(
                        i,
                        shapes.get(i - 1),
                        "Test Object " + i,
                        ObjectEntity.ObjectType.HOUSE,
                        i,
                        new Timestamp(System.currentTimeMillis()),
                        new Timestamp(System.currentTimeMillis())));
            }

            // save to database
            for (ObjectEntity object : objectEntities) {
                object.saveToDb(conn);
            }
        }
    }
}
