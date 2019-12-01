package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ImageEntity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingFXUtils;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import oracle.ord.im.OrdImage;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class AppController {

    @FXML private TabPane rightTabPane;
    @FXML private BorderPane appPane;
    @FXML public TextField textOutputField;
    @FXML private ImageView imageViewField;
    @FXML private Tab multimediaTab;
    @FXML private Pagination imgPagination;
    @FXML private TextField imageTitleField;
    @FXML private DatePicker imageTakenField;
    @FXML private Button rotateRightImgBtn;
    @FXML private Button rotateLeftImgBtn;
    @FXML private Button saveImgBtn;
    @FXML private Button deleteImgBtn;
    List<ImageEntity> images;
    ImageView[] imageViews;
    private Connection connection;
    private boolean multimediaSelected = false;

    public void inializeSpatialObjects(Connection dbc) throws InitException {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);
        SpatialController SDOPanelCtl = new SpatialController();
        swingNode.setContent(SDOPanelCtl.getView());
        try {
            SDOPanelCtl.setModel(ObjectEntity.loadShapesFromDb(dbc));
            SDOPanelCtl.getView().repaint();
            appPane.setCenter(swingNode);


        } catch (Exception e) {
            this.setTextOutputField("Error: Unable to initialize objects from database.");
            throw new InitException();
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

    public void getMultimediaForObject() throws Exception{

        if (multimediaTab.isSelected() && multimediaSelected == false) {
            multimediaSelected = true;
            //get actually selected object
            ObjectEntity selectedObject = new ObjectEntity(1, null, null, null, 1, null, null);
            try {
                Connection conn = DBConnection.getInstance();
                images = selectedObject.loadImagesForObject(conn);
                imageViews = new ImageView[images.size()];
                imgPagination.setPageCount(images.size());
                imgPagination.setCurrentPageIndex(3);
                imgPagination.setMaxPageIndicatorCount(5);
                imgPagination.setPageFactory((pageIndex) -> {
                    ImageEntity imageEntity = images.get(pageIndex);
                    Image image = null;
                    try {
                        image = imageEntity.loadImageFromDb(conn);

                    } catch (SQLException | Entity.NotFoundException | IOException e ) {
                        e.printStackTrace();
                    }

                    imageEntity.setImageProperty(image);

                    imageTakenField.setValue(imageEntity.getTaken().toLocalDateTime().toLocalDate());
                    imageTitleField.setText(imageEntity.getTitle());
                    ImageView imageView = new ImageView();
                    imageView.setImage(imageEntity.getImageProperty());

                    imageView.imageProperty().bindBidirectional(imageEntity.getImagePropertyAsProperty());

                    return imageView;
                });

            } catch (Entity.NotFoundException e) {
                this.setTextOutputField("No images found for selected object!");
            } catch (SQLException | IOException e) {
                setTextOutputField("Error: loading images failed");
            }
        }
    }

    public void saveImg()  {
        if (images != null) {
            Connection conn = DBConnection.getInstance();
            ImageEntity imageEntity = images.get(imgPagination.getCurrentPageIndex());
            imageEntity.setTitle(imageTitleField.getText());
            imageEntity.setTaken(Timestamp.valueOf(imageTakenField.getValue().atStartOfDay()));
            try {
                imageEntity.saveToDb(conn);
                imageEntity.updateOrdImageInDb(conn);
                conn.commit();
            }
            catch (Exception e) {
                setTextOutputField("Error: Saving image failed");
            }
        }
    }
    public void deleteImg() {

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
            setTextOutputField("Error: Image rotation failed");
        }
        finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    public void setTextOutputField(String message) {
        this.textOutputField.setText(message);
    }
    public void setConnection(Connection conn){
        this.connection = conn;
    }

    public class InitException extends Exception{

    }
}
