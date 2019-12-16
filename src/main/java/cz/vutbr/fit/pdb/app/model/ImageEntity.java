package cz.vutbr.fit.pdb.app.model;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.sql.*;
import oracle.jdbc.*;
import oracle.ord.im.*;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;

/**
 * @author Silvester Lipjanec
 * Object and procedures for in app manipulation of images and their attributes
 */
public class ImageEntity extends Entity {
    private static final String SQL_SELECT_DATA = "SELECT title, taken, object_fk FROM images WHERE image_id = ?";
    private static final String SQL_SELECT_IMAGE = "SELECT image FROM images WHERE image_id = ?";
    private static final String SQL_SELECT_IMAGE_FOR_UPDATE = "SELECT image FROM images WHERE image_id = ? FOR UPDATE";
    private static final String SQL_INSERT_NEW = "INSERT INTO images (image, title, taken, object_fk) VALUES (ordsys.ordimage.init(), ?, ?, ?)";
    private static final String SQL_UPDATE_DATA = "UPDATE images SET title = ?, taken = ?, object_fk = ? WHERE image_id = ?";
    private static final String SQL_UPDATE_IMAGE = "UPDATE images SET image = ? WHERE image_id = ?";
    private static final String SQL_UPDATE_STILLIMAGE = "UPDATE images i SET i.image_si = SI_StillImage(i.image.getContent()) WHERE i.image_id = ?"; // an SQL method call needs to be on table.column, not just column
    private static final String SQL_UPDATE_STILLIMAGE_META = "UPDATE images SET image_ac = SI_AverageColor(image_si), image_ch = SI_ColorHistogram(image_si), image_pc = SI_PositionalColor(image_si), image_tx = SI_Texture(image_si) WHERE image_id = ?";
    private static final String SQL_SIMILAR_IMAGE = "SELECT dst.image_id, SI_ScoreByFtrList(new SI_FeatureList(src.image_ac,?,src.image_ch,?,src.image_pc,?,src.image_tx,?),dst.image_si) AS similarity FROM images src, images dst WHERE (src.image_id = ?) AND (src.image_id <> dst.image_id) ORDER BY similarity ASC";
    private static final String SQL_SELECT_ANY = "SELECT image_id FROM images WHERE image_id = ?";
    private static final String SQL_DELETE_IMAGE = "DELETE FROM images WHERE image_id = ?";

    protected static final String TABLE_NAME = "images"; //take as example
    protected static final String ID_FIELD = "image_id";

    private OrdImage image;
    private String title;
    private Timestamp taken;
    private int object_fk;
    private ObjectProperty<Image> imageProperty;

    public ImageEntity(OrdImage image, String title, Timestamp taken, int object_fk) {
        this.id = -1;
        this.image = null;
        this.title = title;
        this.taken = taken;
        this.object_fk = object_fk;
        this.imageProperty  = new SimpleObjectProperty<>();
        setNew(true);
    }

    public ImageEntity(int image_id, String title, Timestamp taken, int object_fk) {
        this.id = image_id;
        this.image = null;
        this.imageProperty  = new SimpleObjectProperty<>();
        this.title = title;
        this.taken = taken;
        this.object_fk = object_fk;
        setDirty(false);
    }

    public ImageEntity(int image_id, OrdImage image, String title, Timestamp taken, int object_fk) {
        this.id = image_id;
        this.image = null;
        this.imageProperty  = new SimpleObjectProperty<>();
        this.title = title;
        this.taken = taken;
        this.object_fk = object_fk;
        setDirty(false);
    }

    public ImageEntity(Connection connection, int image_id) throws NotFoundException, SQLException  {
        this.id = image_id;
        this.imageProperty  = new SimpleObjectProperty<>();
        this.loadFromDb(connection);
    }

    public Image getImageProperty() {
        return imageProperty.get();
    }

    public ObjectProperty<Image> getImagePropertyAsProperty() {
        return imageProperty;
    }

    public ObjectProperty<Image> imagePropertyProperty() {
        return imageProperty;
    }

    public void setImageProperty(Image imageProperty) {
        this.imageProperty.set(imageProperty);
    }

    public OrdImage getImage() {
        return image;
    }

    public void setImage(OrdImage image) {
        setDirty(true);
        this.image = image;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        setDirty(true);
        this.title = title;
    }

    public Timestamp getTaken() {
        return taken;
    }

    public void setTaken(Timestamp taken) {
        setDirty(true);
        this.taken = taken;
    }

    public int getObject_fk() {
        return object_fk;
    }

    public void setObject_fk(int object_fk) {
        setDirty(true);
        this.object_fk = object_fk;
    }


    /**
     * Load properties of the Image based on its id from a database.
     *
     * @param connection database connection
     * @throws SQLException      SQL error
     * @throws NotFoundException the product of this particular code is not in the database
     */
    public void loadFromDb(Connection connection) throws SQLException, NotFoundException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_DATA)) {
            preparedStatement.setInt(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    this.title = resultSet.getString(1);
                    this.taken = resultSet.getTimestamp(2);
                    this.object_fk = resultSet.getInt(3);
                } else {
                    throw new NotFoundException();
                }
            }
        }
    }

    /**
     * Save properties of the Image to a database.
     *
     * @param connection database connection
     * @throws SQLException SQL error
     */
    public void saveToDb(Connection connection) throws SQLException {
        try {
            if (this.Exists()) {
                try (PreparedStatement preparedStatementUpdate = connection.prepareStatement(SQL_UPDATE_DATA)) {
                    preparedStatementUpdate.setString(1, title);
                    preparedStatementUpdate.setTimestamp(2, taken);
                    preparedStatementUpdate.setInt(3, object_fk);
                    preparedStatementUpdate.setInt(4, id);
                    // try the update id the insert failed
                    preparedStatementUpdate.executeUpdate();
                }
            }
        }
        catch (Exception e ){
            String[] generatedKeyColumns = new String[]{"image_id"};
            try (PreparedStatement preparedStatementInsert = connection.prepareStatement(SQL_INSERT_NEW, generatedKeyColumns)) {
                preparedStatementInsert.setString(1, title);
                preparedStatementInsert.setTimestamp(2, taken);
                preparedStatementInsert.setInt(3, object_fk);
                int affectedRows = preparedStatementInsert.executeUpdate();
                if(affectedRows == 0) {
                    throw new SQLException("Saving of image failed, no rows affected.");
                }
                try (ResultSet generatedKeys = preparedStatementInsert.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        this.setId(generatedKeys.getInt(1));
                    }
                    else {
                        throw new SQLException("Saving of image failed, no ID obtained.");
                    }
                }
            }
        }
    }

    /**
     * Load an Image of the ImageEnitity from a database and save it to a local file.
     *
     * @param connection database connection
     * @param filename   file title where to save the image
     * @throws SQLException      SQL error
     * @throws NotFoundException the product of this particular code is not in the database
     * @throws IOException       I/O error
     */
    public void loadImageFromDbToFile(Connection connection, String filename) throws SQLException, NotFoundException, IOException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGE)) {
            preparedStatement.setInt(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    final OracleResultSet oracleResultSet = (OracleResultSet) resultSet;
                    final OrdImage ordImage = (OrdImage) oracleResultSet.getORAData(1, OrdImage.getORADataFactory());
                    ordImage.getDataInFile(filename);

                    image = ordImage;
                } else {
                    throw new NotFoundException();
                }
            }
        }
    }

    public Image loadImageFromDb(Connection connection) throws SQLException, NotFoundException, IOException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGE)) {
            preparedStatement.setInt(1, id);
             try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    final OracleResultSet oracleResultSet = (OracleResultSet) resultSet;
                    final OrdImage ordImage = (OrdImage) oracleResultSet.getORAData(1, OrdImage.getORADataFactory());
                    BufferedImage bufferedImg = ImageIO.read(new ByteArrayInputStream(ordImage.getDataInByteArray()));
                    Image image = SwingFXUtils.toFXImage(bufferedImg, null);
                    this.image = ordImage;
                    this.setImageProperty(image);
                    return image;
                } else {
                    throw new NotFoundException();
                }
            }
        }
    }

    public OrdImage selectOrdImageForUpdate(Connection connection) throws SQLException, NotFoundException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SELECT_IMAGE_FOR_UPDATE)) {
            preparedStatement.setInt(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    final OracleResultSet oracleResultSet = (OracleResultSet) resultSet;
                    return (OrdImage) oracleResultSet.getORAData(1, OrdImage.getORADataFactory());
                } else {
                    throw new NotFoundException();
                }
            }
        }
    }

    private void recreateStillImageData(Connection connection) throws SQLException {
        try (PreparedStatement preparedStatementSi = connection.prepareStatement(SQL_UPDATE_STILLIMAGE)) {
            preparedStatementSi.setInt(1, id);
            preparedStatementSi.executeUpdate();
        }
        try (PreparedStatement preparedStatementSiMeta = connection.prepareStatement(SQL_UPDATE_STILLIMAGE_META)) {
            preparedStatementSiMeta.setInt(1, id);
            preparedStatementSiMeta.executeUpdate();
        }
    }

    /**
     * Load an Image of the object from a local file and save it in a database.
     *
     * @param connection database connection
     * @param filename   file title where to load the image from
     * @throws SQLException      SQL error
     * @throws NotFoundException the product of this particular code is not in the database
     * @throws IOException       I/O error
     */
    public void saveImageToDbFromFile(Connection connection, String filename) throws SQLException, NotFoundException, IOException {
        final boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            OrdImage ordImage;
            try {
                // at first, try to get the image from an existing row
                ordImage = selectOrdImageForUpdate(connection);
            } catch (SQLException ex) {
                String[] generatedKeyColumns = new String[]{"image_id"};
                try (PreparedStatement preparedStatementInsert = connection.prepareStatement(SQL_INSERT_NEW, generatedKeyColumns)) {
                    preparedStatementInsert.setString(1, title);
                    preparedStatementInsert.setTimestamp(2, taken);
                    preparedStatementInsert.setInt(3,object_fk);
                    // insert a new row if the suitable row does not exist
                    int affectedRows = preparedStatementInsert.executeUpdate();
                    if(affectedRows == 0) {
                        throw new SQLException(ERR_INSERT);
                    }
                    try (ResultSet generatedKeys = preparedStatementInsert.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            this.setId(generatedKeys.getInt(1));
                        }
                        else {
                            throw new SQLException(ERR_SAVE);
                        }
                    }
                }
                // get the image from the previously inserted row
                ordImage = selectOrdImageForUpdate(connection);
            }
            ordImage.loadDataFromFile(filename);
            ordImage.setProperties();
            this.image = ordImage;
            try (PreparedStatement preparedStatementUpdate = connection.prepareStatement(SQL_UPDATE_IMAGE)) {
                final OraclePreparedStatement oraclePreparedStatement = (OraclePreparedStatement) preparedStatementUpdate;
                oraclePreparedStatement.setORAData(1, ordImage);
                preparedStatementUpdate.setInt(2, id);
                preparedStatementUpdate.executeUpdate();
            }
            recreateStillImageData(connection);
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }
    /**
     * update imageproxy in a database.
     *
     * @param connection database connection
     * @throws SQLException      SQL error
     * @throws NotFoundException the product of this particular code is not in the database
     * @throws IOException       I/O error
     */
    public void updateOrdImageInDb(Connection connection) throws SQLException, NotFoundException, IOException {
        final boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            this.image.setProperties();
            try (PreparedStatement preparedStatementUpdate = connection.prepareStatement(SQL_UPDATE_IMAGE)) {
                final OraclePreparedStatement oraclePreparedStatement = (OraclePreparedStatement) preparedStatementUpdate;
                oraclePreparedStatement.setORAData(1, this.image);
                preparedStatementUpdate.setInt(2, id);
                preparedStatementUpdate.executeUpdate();
            }
            recreateStillImageData(connection);
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }
    /**
     * Find most similar Image to the current Image based on several criteria.
     *
     * @param connection database connection
     * @param weightAC   average color criteria
     * @param weightCH   color histogram criteria
     * @param weightPC   positional color criteria
     * @param weightTX   texture criteria
     * @return object of the found product
     * @throws SQLException      SQL error
     * @throws NotFoundException the suitable product is not in the database
     */
    public ImageEntity findTheMostSimilar(Connection connection, double weightAC, double weightCH, double weightPC, double weightTX) throws SQLException, NotFoundException, IOException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_SIMILAR_IMAGE)) {
            preparedStatement.setDouble(1, weightAC);
            preparedStatement.setDouble(2, weightCH);
            preparedStatement.setDouble(3, weightPC);
            preparedStatement.setDouble(4, weightTX);
            preparedStatement.setInt(5, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    final int image_id = resultSet.getInt(1);
                    ImageEntity similarImage = new ImageEntity(connection, image_id);
                    similarImage.loadImageFromDb(connection);
                    return similarImage;
                } else {
                    throw new NotFoundException();
                }
            }
        }
    }

    public int deleteFromDb(Connection connection) throws SQLException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(SQL_DELETE_IMAGE)) {
            preparedStatement.setInt(1, id);

            int row = preparedStatement.executeUpdate();
            return row;
        }
    }

    final static String SQL_EXIST = "select distinct t."+ID_FIELD+" from "+TABLE_NAME+" t where t."+ID_FIELD+"= ?";
    @Override
    public boolean idExists(int id) throws NotFoundException {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_EXIST);
            ps.setInt(1, id);

            if (ps.executeQuery().next()) {
                return true;
            } else throw new NotFoundException();
        } catch (SQLException e) {
            System.err.println("Exist query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        throw new NotFoundException();
    }

    @Override
    public int insert() {
        return 0;
    }

    @Override
    public int update() {
        return 0;
    }

    @Override
    public void delete() {
        return;
    }

    final static String SQL_SELECT = "SELECT o.IMAGE_ID, o.image, o.title, o.taken, o.object_fk FROM images o";
    @Override
    public List<ImageEntity> select() {
        List<ImageEntity> lst = new LinkedList<ImageEntity>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_SELECT)) {
            try (OracleResultSet rs = (OracleResultSet) ps.executeQuery()) {
                ImageEntity iE = null;
                while (rs.next()) {
                    iE = new ImageEntity(rs.getInt(1), (OrdImage) rs.getORAData(2, OrdImage.getORADataFactory()), rs.getString(3), rs.getTimestamp(4), rs.getInt(5));
                    lst.add(iE);
                }
            } catch (SQLException e) {

            }
        } catch (SQLException e) {

        }
        return lst;
    }


}
