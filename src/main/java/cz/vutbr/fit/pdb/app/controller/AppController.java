package cz.vutbr.fit.pdb.app.controller;

//import com.sun.org.apache.xml.internal.security.algorithms.implementations.ECDSAUtils;
import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ImageEntity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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

public class AppController implements  MarkedChangeListener {

    @FXML private TabPane rightTabPane;
    @FXML private BorderPane appPane;
    @FXML public TextField textOutputField;
    /************** tabs **************************/
    @FXML private Tab informationTab;
    @FXML private Tab ownershipTab;
    @FXML private Tab multimediaTab;
    @FXML private Tab filterTab;

    /************* nested controllers ***************/
    @FXML private OwnershipController ownershipTabPageController;
    @FXML private MultimediaController multimediaTabPageController;
    @FXML private InformationsController informationTabPageController;
    @FXML private FilterController filterTabPageController;

    List<ObjectEntity> objectEntities;
    private SpatialController SDOPanelCtl;
    private ObjectEntity selectedObject = null;

    public void inializeSpatialPane(Connection dbc, boolean initObjects) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);
        SDOPanelCtl = new SpatialController();
        initMCListeners();
        swingNode.setContent(SDOPanelCtl.getView());
        try {
            if(initObjects == true) {
                objectEntities = new ObjectEntity(null).select();
                SDOPanelCtl.setModel(objectEntities);
                SDOPanelCtl.getView().repaint();
            }
        } catch (Exception e) {
            this.setTextOutputField("Error: Unable to initialize objects from database.");
        }
        finally {
            appPane.setCenter(swingNode);
            sendAppToNestedControllers();
        }

    }
    public void initAppPane(){
        appPane.setRight(rightTabPane);
        appPane.setLeft(null);
        appPane.setCenter(null);
        appPane.setBottom(textOutputField);
    }

    private void initMCListeners(){
        SDOPanelCtl.addListener(this);
        SDOPanelCtl.addListener(multimediaTabPageController);
        SDOPanelCtl.addListener(informationTabPageController);
        SDOPanelCtl.addListener(ownershipTabPageController);
        SDOPanelCtl.addListener(filterTabPageController);
    }

    private void sendAppToNestedControllers(){
        multimediaTabPageController.setAppController(this);
        informationTabPageController.setAppController(this);
        ownershipTabPageController.setAppController(this);
        filterTabPageController.setAppController(this);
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

    public void setTextOutputField(String message) {
        this.textOutputField.setText(message);
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        setTextOutputField("Selected object with id "+SDOPanelCtl.getMarked().getId());
    }

    public void multimediaTabChange() {
        if(multimediaTab.isSelected()) {
            multimediaTabPageController.getMultimediaForObject();
        } //else nothing, you are leaving tab
    }

    public void informationTabChange() {
        if(informationTab.isSelected()) {
            informationTabPageController.getObjectInformations();
        } //else nothing, you are leaving tab
    }

    public void ownershipTabChange() {
        if(ownershipTab.isSelected()) {
           ownershipTabPageController.getOwnersForObject();
            ownershipTabPageController.setOwnershipDropdown();
        } //else nothing, you are leaving tab
    }

    public void filterTabChange() {
        if(filterTab.isSelected()) {
           // multimediaTabPageController.getMultimediaForObject();
        } //else nothing, you are leaving tab
    }

    public int getSelectedTabIdx() {
        return rightTabPane.getSelectionModel().getSelectedIndex();
    }

    public Timestamp getNow(){
        return new Timestamp(System.currentTimeMillis());
    }

    public Timestamp getFuture() {
        return Timestamp.valueOf(String.format("9999-12-31 23:59:59"));
    }

    public Timestamp getTimeFromField(DatePicker field){
        return field.getValue() != null ? Timestamp.valueOf(field.getValue().atStartOfDay()) : null;
    }


    public class InitException extends Exception{

    }
}
