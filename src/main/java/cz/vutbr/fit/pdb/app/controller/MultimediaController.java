package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ImageEntity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import oracle.ord.im.OrdImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * @author Silvester Lipjanec
 * Controller for multimedia data
 * Takes care about processing multimedia data
 */
public class MultimediaController implements Initializable, MarkedChangeListener {


    @FXML private Pagination imgPagination;
    @FXML private TextField imageTitleField;
    @FXML private DatePicker imageTakenField;
    @FXML private TextField featureAC;
    @FXML private TextField featureCH;
    @FXML private TextField featurePC;
    @FXML private TextField featureTX;
    @FXML private AnchorPane root;

    List<ImageEntity> images;
    private boolean multimediaSelected = false;
    private ArrayList<String> imgExtensionList;
    private ObjectEntity selectedObject = null;
    private AppController appController;


    @Override
    public void initialize(URL location, ResourceBundle resources) {

        imgExtensionList = new ArrayList<>();
        imgExtensionList.add("*.jpg");
        imgExtensionList.add("*.png");
        imgExtensionList.add("*.gif");
        imgExtensionList.add("*.jpeg");
        imgExtensionList.add("*.tiff");

    }

    /**
     * Method retrieve multimedia image entities based on selected object.
     * Takes care about putting images into pagination
     */
    public void getMultimediaForObject() {

        if (multimediaSelected == false) {
            initMultimediaTab();
            if( selectedObject != null){
                try {
                    Connection conn = DBConnection.getInstance();
                    images = selectedObject.loadImagesForObject(conn);
                    for(ImageEntity imageEntity: images){
                        Image image = null;
                        try {
                            image = imageEntity.loadImageFromDb(conn);

                        } catch (SQLException | Entity.NotFoundException | IOException e ) {
                            e.printStackTrace();
                        }
                        imageEntity.setImageProperty(image);
                    }
                    imgPagination.setPageCount(images.size());
                    imgPagination.setCurrentPageIndex(0);
                    imgPagination.setMaxPageIndicatorCount(5);
                    multimediaSelected = true;
                } catch (Entity.NotFoundException e) {
                    this.setTextOutputField("No images found for selected object!");
                } catch (SQLException | IOException e) {
                    setTextOutputField("Error: loading images failed");
                } finally {
                    setPaginationFactory();
                }
            }
            else {
                setTextOutputField("Warning: Please select object!");
            }
        }
    }

    /**
     * Method set pagination factory
     * Result is pagination of images if there is any image
     * or 1 empty page if there is not any image.
     */
    private void setPaginationFactory() {
        imgPagination.setPageFactory((pageIndex) -> {
            ImageView imageView = new ImageView();
            if( images != null && !images.isEmpty()) {
                ImageEntity imageEntity = images.get(pageIndex);
                imageTakenField.setValue(imageEntity.getTaken() != null ? imageEntity.getTaken().toLocalDateTime().toLocalDate() : null);
                imageTitleField.setText(imageEntity.getTitle());
                imageView.setImage(imageEntity.getImageProperty());
                imageView.imageProperty().bindBidirectional(imageEntity.getImagePropertyAsProperty());
            }
            imageView.setFitHeight(230);
            imageView.setFitWidth(230);
            imageView.setPreserveRatio(true);
            return imageView;
        });
    }

    /**
     * Set initial values for fields that takes place in multimedia tab
     */
    private void initMultimediaTab() {
        imgPagination.setPageCount(1);
        images = null;
        imageTitleField.setText(null);
        imageTakenField.setValue(null);
    }

    /**
     * Update image properties by input fields filled in tab and save them into database
     */
    public void saveImg()  {
        if (images != null) {
            try {
                Connection conn = DBConnection.getInstance();
                ImageEntity imageEntity = images.get(imgPagination.getCurrentPageIndex());
                imageEntity.setTitle(imageTitleField.getText());
                imageEntity.setTaken(imageTakenField.getValue() != null ? Timestamp.valueOf(imageTakenField.getValue().atStartOfDay()) : null);
                try {
                    imageEntity.saveToDb(conn);
                    imageEntity.updateOrdImageInDb(conn);
                    setTextOutputField("All changes saved successfully.");
                } catch (Exception e) {
                    setTextOutputField("Error: Saving image failed.");
                }
            } catch (SQLException e) {
                setTextOutputField("ERROR: Failed to connect to database.");
            }
        }
    }

    /**
     * Delete image from database based on selected image in pagination
     */
    public void deleteImg() {
        if (images != null) {
            try {
                Connection conn = DBConnection.getInstance();
                ImageEntity imageEntity = images.get(imgPagination.getCurrentPageIndex());
                imageEntity.deleteFromDb(conn);
                images.remove(imageEntity);
                imgPagination.setPageCount(imgPagination.getPageCount() - (images.isEmpty() ? 0 : 1));
                setPaginationFactory();
                setTextOutputField("Image sucessfully deleted.");
            } catch ( Exception e) {
                setTextOutputField("Error occured during deleting image!");
            }
        }
    }

    /**
     * Call method for rotating image with appropriate angle for rotating image left
     * @throws SQLException
     */
    public void rotateLeftImg() throws SQLException {
        if(images != null) {
            rotateImg(-90);
        }

    }

    /**
     * Call method for rotating image with appropriate angle for rotating image right
     * @throws SQLException
     */
    public void rotateRightImg() throws SQLException {
        if(images != null) {
            rotateImg(90);
        }
    }

    /**
     * Rotate image and save rotated image into database based on degree parameter
     * @param degree
     * @throws SQLException
     */
    public void rotateImg(float degree) throws SQLException{
        Connection conn = DBConnection.getInstance();
        final boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        ImageEntity imageEntity = images.get(imgPagination.getCurrentPageIndex());
        try {
            OrdImage imageProxy = imageEntity.selectOrdImageForUpdate(conn);
            imageProxy.process("rotate="+degree);
            imageEntity.setImage(imageProxy);
            BufferedImage bufferedImg = ImageIO.read(new ByteArrayInputStream(imageProxy.getDataInByteArray()));
            Image img  = SwingFXUtils.toFXImage(bufferedImg, null);
            imageEntity.setImageProperty(img);
        }
        catch (Exception e) {
            setTextOutputField("Error: Image rotation failed.");
        }
        finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    /**
     * Allows to browse in file system to find image you want to save.
     * Save choosen image into database
     * Takes care about updating pagination with new image
     */
    @FXML
    public void insertNewImg() {

        if(selectedObject != null) {

            final FileChooser fileChooser = new FileChooser();
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image files", imgExtensionList));
            File file = fileChooser.showOpenDialog(null);
            if (file != null) {
                setTextOutputField("Uploaded image: " + file.getAbsolutePath());
                //add new imageEntity with id which don't exist in d
                try {
                    Connection connection = DBConnection.getInstance();
                    ImageEntity newImageEntity = new ImageEntity(-1, null, null, null, selectedObject.getId());
                    newImageEntity.saveToDb(connection);

                    BufferedImage bufferedImg = ImageIO.read(file.getAbsoluteFile());
                    Image image = SwingFXUtils.toFXImage(bufferedImg, null);
                    newImageEntity.setImageProperty(image);
                    newImageEntity.saveImageToDbFromFile(connection, file.getAbsolutePath());
                    boolean firstImageInsert = false;
                    if(images == null || images.isEmpty()) {
                        firstImageInsert = true;
                        images = new ArrayList<ImageEntity>();
                    }
                    images.add(newImageEntity);
                    setPaginationFactory();

                    imgPagination.setPageCount(imgPagination.getPageCount() + ( firstImageInsert ?  0 : 1));
                    imgPagination.setCurrentPageIndex(imgPagination.getPageCount() - (firstImageInsert ? 0 : 1));

                    imageTitleField.setText(null);
                    imageTakenField.setValue(null);

                } catch (SQLException | IOException | Entity.NotFoundException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Find most similar image base according to image currently set in pagination
     * based on defined list of features which a user can set.
     * Open now window with most similar image found in database and his properties
     */
    public void findMostSimilar() {
        if(images.size() > 0) {
            try {
                setTextOutputField("Processing, please wait...");
                Connection conn = DBConnection.getInstance();
                ImageEntity firstImage = images.get(imgPagination.getCurrentPageIndex());
                final ImageEntity similarImage = firstImage.findTheMostSimilar(conn,
                        getFeatureVal(featureAC),
                        getFeatureVal(featureCH),
                        getFeatureVal(featurePC),
                        getFeatureVal(featureTX));
                setTextOutputField("Most similar is image with id "+similarImage.getId());

                ImageView imageView = new ImageView();
                imageView.setImage(similarImage.getImageProperty());
                imageView.setPreserveRatio(true);
                imageView.setFitWidth(400);
                imageView.setFitHeight(400);
                imageView.setLayoutY(75);
                imageView.setLayoutX(10);
                //Creating a Group object
                Label taken = new Label("Taken: " + similarImage.getTaken().toString());
                Label title = new Label("Image title: "+similarImage.getTitle());
                taken.setLayoutY(30);
                taken.setLayoutX(10);
                title.setLayoutY(10);
                title.setLayoutX(10);
                Group root = new Group();
                root.getChildren().add(title);
                root.getChildren().add(taken);
                root.getChildren().add(imageView);
                Stage modal = new Stage();
                //Creating a scene object
                Scene scene = new Scene(root, 450, 500);

                //Setting title to the Stage
                modal.setTitle("Most similar image");

                //Adding scene to the stage
                modal.setScene(scene);

                //Displaying the contents of the stage
                modal.show();
            }catch (Exception e){
                setTextOutputField("Error occured while looking for most similar image!");
            }
        }
    }

    /**
     * Helper for getting right value from text field input
     * @param feature
     * @return
     */
    private double getFeatureVal(TextField feature) {

        return feature.getText().isEmpty() ? Double.parseDouble(feature.getPromptText()) : Double.parseDouble(feature.getText());

    }

    /**
     * Method called after every change of selected object
     * Call method for retrieve multimedia for new selected object
     * and set parameters.
     * @param selectedObject new selected object
     */
    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        multimediaSelected = false;
        this.selectedObject = selectedObject;

        if(appController.getSelectedTabIdx() == 2 ) { //multimedia
            getMultimediaForObject();
        }
    }

    /**
     * Method set instance of AppController
     * @param appController
     */
    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    /**
     * Set output field by calling appcontroller method
     * @param text
     */
    private void setTextOutputField(String text) {
        appController.setTextOutputField(text);
    }

}
