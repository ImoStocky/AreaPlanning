package cz.vutbr.fit.pdb.app;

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
public class ImageEntityTest
        extends TestCase {
    private OracleDataSource ods;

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
    public void testImageEntity() throws Exception {
        try (Connection conn = ods.getConnection()) {

            final List<ImageEntity> images = new ArrayList<>();
            // new products
            for (int i = 1; i <= 4; i++) {
                images.add(new ImageEntity(i, "house " + i, new Timestamp(System.currentTimeMillis()), 1));
            }
            // save to database
            for (ImageEntity image : images) {
                image.saveToDb(conn);
            }
            // set images
            for (ImageEntity image : images) {
                image.saveImageToDbFromFile(conn, "./images/house" + image.getImage_id() + ".jpg");
            }
            // get pictures
            for (ImageEntity image : images) {
                image.loadImageFromDbToFile(conn, "./images/house" + image.getImage_id() + "-out.jpg");
            }
            // similarity search
            final ImageEntity firstImage = images.get(0);
            final ImageEntity similarImage = firstImage.findTheMostSimilar(conn, 0.3, 0.3, 0.1, 0.3);
            System.out.println("The most similar to " + firstImage.getImage_id() + " is " + similarImage.getImage_id());
        }
    }
}