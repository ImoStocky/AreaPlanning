package cz.vutbr.fit.pdb.app.controller;

//import com.sun.org.apache.xml.internal.security.algorithms.implementations.ECDSAUtils;
import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ImageEntity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.embed.swing.SwingFXUtils;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import oracle.ord.im.OrdImage;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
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

public class AppController implements Initializable, MarkedChangeListener {

    @FXML private TabPane rightTabPane;
    @FXML private BorderPane appPane;
    @FXML public TextField textOutputField;
    @FXML private ImageView imageViewField;
    @FXML private Tab multimediaTab;
    @FXML private Pagination imgPagination;
    @FXML private TextField imageTitleField;
    @FXML private DatePicker imageTakenField;
    @FXML private TextField featureAC;
    @FXML private TextField featureCH;
    @FXML private TextField featurePC;
    @FXML private TextField featureTX;

    List<ImageEntity> images;

    private Connection connection;
    private boolean multimediaSelected = false;
    private ArrayList<String> imgExtensionList;
    private SpatialController SDOPanelCtl;

    public void inializeSpatialPane(Connection dbc, boolean initObjects) {
        final SwingNode swingNode = new SwingNode();
        //createAndSetSwingContent(swingNode);
        JPanel panel = new SpatialView(500,500);
        swingNode.setContent(panel);
        SDOPanelCtl = new SpatialController();
        SDOPanelCtl.addListener(this);
        swingNode.setContent(SDOPanelCtl.getView());
        try {
            if(initObjects == true) {
                SDOPanelCtl.setModel(new ObjectEntity(null).select());
                SDOPanelCtl.getView().repaint();
            }
        } catch (Exception e) {
            this.setTextOutputField("Error: Unable to initialize objects from database.");
        }
        finally {
            appPane.setCenter(swingNode);
        }

    }
    public void initAppPane(){
        appPane.setRight(rightTabPane);
        appPane.setLeft(null);
        appPane.setCenter(null);
        appPane.setBottom(textOutputField);
    }

    private void createAndSetSwingContent(final SwingNode swingNode) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JPanel panel = new SpatialView(500,500);
                swingNode.setContent(panel);
            }
        });
    }
    /******************* MULTIMEDIA CONTROL *******************************/
    public void multimediaTabChange() {

        getMultimediaForObject();

    }

    public void getMultimediaForObject() {

        if (multimediaTab.isSelected() && multimediaSelected == false) {
            initMultimediaTab();
            ObjectEntity selectedObject = SDOPanelCtl.getMarked();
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
    private void initMultimediaTab() {
        imgPagination.setPageCount(1);
        images = null;
        imageTitleField.setText(null);
        imageTakenField.setValue(null);
    }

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
    public void rotateLeftImg() throws SQLException {
        if(images != null) {
           rotateImg(-90);
        }

    }
    public void rotateRightImg() throws SQLException {
        if(images != null) {
            rotateImg(90);
        }
    }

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
    @FXML
    public void insertNewImg() {

        ObjectEntity selectedObject = SDOPanelCtl.getMarked();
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

    private double getFeatureVal(TextField feature) {

        return feature.getText().isEmpty() ? Double.parseDouble(feature.getPromptText()) : Double.parseDouble(feature.getText());

    }
    /******************* END OF MULTIMEDIA CONTROL *******************************/

    public void setTextOutputField(String message) {
        this.textOutputField.setText(message);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        imgExtensionList = new ArrayList<>();
        imgExtensionList.add("*.jpg");
        imgExtensionList.add("*.png");
        imgExtensionList.add("*.gif");
        imgExtensionList.add("*.jpeg");
        imgExtensionList.add("*.tiff");

    }

    @Override
    public void markedChanged() {
        multimediaSelected = false;
        setTextOutputField("Selected object with id "+SDOPanelCtl.getMarked().getId());
        getMultimediaForObject();
    }

    public class InitException extends Exception{

    }
}
