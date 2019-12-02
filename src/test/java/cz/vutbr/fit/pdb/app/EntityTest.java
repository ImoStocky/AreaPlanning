package cz.vutbr.fit.pdb.app;

import cz.vutbr.fit.pdb.app.controller.PersistenceManager;
import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import junit.framework.TestCase;
import oracle.jdbc.pool.OracleDataSource;
import org.hamcrest.Factory;
import org.junit.BeforeClass;
import org.junit.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedList;
import java.util.List;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.junit.Assert.assertThat;

public class EntityTest extends TestCase {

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
        } catch (SQLException e) {
            System.out.println(e.getMessage());
            fail("Connecting failed");
        }
            //ArrayList<ObjectEntity> objectEntities = new ArrayList<ObjectEntity>();
        ObjectEntity tmp = shapes.get(0);
        Timestamp future = tmp.future();
        for (int i = 1; i <= 5; i++) {

            ObjectEntity obj = shapes.get(i);
            obj.setTitle("Test Object " + i);
            obj.setObject_type(ObjectEntity.ObjectType.HOUSE);
            obj.setVfrom(new Timestamp(System.currentTimeMillis()));
            obj.setVto(obj.future());

        }


        List<ObjectEntity> fromDb = (List<ObjectEntity>) pm.pull(shapes.get(0));
        for (int i = 0; i < fromDb.size(); i++) {
            if (shapes.get(0).getTitle()!=fromDb.get(0).getTitle()) {
                System.out.println("Mismatch!");
                fail("Mismatched test");
            }
        }

        // save to database
        shapes = (List<ObjectEntity>) pm.push(shapes);
        shapes.get(1).setTitle("Changed title");
        shapes.get(1).update();

        fromDb = (List<ObjectEntity>) pm.pull(shapes.get(0));
        for (int i = 0; i < fromDb.size(); i++) {
            if (shapes.get(0).getTitle()!=fromDb.get(0).getTitle()) {
                System.out.println("Mismatch!");
                fail("Mismatched test");
            }
        }
    }
}
