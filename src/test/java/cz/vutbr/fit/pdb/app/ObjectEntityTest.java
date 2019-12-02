package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controller.PersistenceManager;
import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import oracle.spatial.geometry.JGeometry;

import java.io.BufferedReader;
import java.io.FileReader;
import java.time.Period;
import java.util.*;

import oracle.jdbc.pool.OracleDataSource;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.ArrayList;
import junit.framework.TestCase;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertThat;
import static org.hamcrest.CoreMatchers.instanceOf;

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
        ods.setUser("xstoff02");
        ods.setPassword("SvHhxWY3");

        // connect to the database
        assertThat(ods.getConnection(), instanceOf(Connection.class));

    }

    @Test
    public void testObjectEntity() throws Exception {

        List<ObjectEntity> shapes;
        PersistenceManager pm = new PersistenceManager();
        shapes = pm.loadShapesFromFile("dbsource/points.csv");
        /**************************************************/

        try (Connection conn = ods.getConnection()) {
            ObjectEntity.setConnection(conn);
            //ArrayList<ObjectEntity> objectEntities = new ArrayList<ObjectEntity>();
            for (int i = 1; i <= 10; i++) {

                ObjectEntity obj = shapes.get(i);
                obj.setTitle(
                        "Test Object " + i);
                        obj.setObject_type(ObjectEntity.ObjectType.HOUSE);

                        obj.setVfrom(new Timestamp(System.currentTimeMillis()));
                        obj.setVto(obj.future());
            }

            // save to database
            for (ObjectEntity object : shapes) {
                object.insert();
            }
        }
    }
}
