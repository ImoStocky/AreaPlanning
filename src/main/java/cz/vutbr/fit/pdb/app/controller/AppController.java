package cz.vutbr.fit.pdb.app.controller;

//import com.sun.org.apache.xml.internal.security.algorithms.implementations.ECDSAUtils;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.embed.swing.SwingNode;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;

import javax.swing.*;
import java.sql.Connection;
import java.sql.Timestamp;
import java.util.List;

public class AppController implements  MarkedChangeListener {

    @FXML private TabPane rightTabPane;
    @FXML private BorderPane appPane;
    @FXML public TextField textOutputField;
    /************** tabs **************************/
    @FXML private Tab informationTab;
    @FXML private Tab ownershipTab;
    @FXML private Tab multimediaTab;
    @FXML private Tab filterTab;
    @FXML private Tab SDOTab;
    @FXML private Tab spatialQueryTab;


    /************* nested controllers ***************/
    @FXML private OwnershipController ownershipTabPageController;
    @FXML private MultimediaController multimediaTabPageController;
    @FXML private InformationsController informationTabPageController;
    @FXML private FilterController filterTabPageController;

    @FXML private SpatialController SDOTabPageController;
    @FXML private SpatialQueryController spatialQueryTabController;



    List<ObjectEntity> objectEntities;
    private ObjectEntity selectedObject = null;

    protected PersistenceManager pm = new PersistenceManager();

    public void inializeSpatialPane(Connection dbc, boolean initObjects) {
        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);
        initMCListeners();

        SDOTabPageController = new SpatialController();

        swingNode.setContent(SDOTabPageController.getView());
        try {
            //if(initObjects == true) {
                objectEntities = (List<ObjectEntity>) pm.pull(new ObjectEntity(null));
                SDOTabPageController.setModel(objectEntities);
                SDOTabPageController.getView().repaint();
            ///}
        } catch (Exception e) {
            this.setTextOutputField("Error: Unable to initialize objects from database.");
        }
        finally {
            appPane.setCenter(swingNode);
            sendAppToNestedControllers();
        }
    }

    public void initAppPane() {
        appPane.setRight(rightTabPane);
        appPane.setLeft(null);
        appPane.setCenter(null);
        appPane.setBottom(textOutputField);
    }

    private void initMCListeners() {
        SDOTabPageController.addListener(this);
        SDOTabPageController.addListener(multimediaTabPageController);
        SDOTabPageController.addListener(informationTabPageController);
        SDOTabPageController.addListener(ownershipTabPageController);
        SDOTabPageController.addListener(filterTabPageController);
    }

    private void sendAppToNestedControllers(){

        multimediaTabPageController.setAppController(this);
        informationTabPageController.setAppController(this);
        ownershipTabPageController.setAppController(this);
        filterTabPageController.setAppController(this);
        SDOTabPageController.setAppController(this);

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
        setTextOutputField("Selected object with id "+ SDOTabPageController.getMarked().getId());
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

    public void SDOTabChange() {
        if(SDOTab.isSelected()) {

        }
    }

    public int getSelectedTabIdx() {
        return rightTabPane.getSelectionModel().getSelectedIndex();
    }

    public static Timestamp getNow(){
        return new Timestamp(System.currentTimeMillis());
    }

    public static Timestamp getFuture() {
        return Timestamp.valueOf(String.format("9999-12-31 23:59:59"));
    }

    public Timestamp getTimeFromField(DatePicker field){
        return field.getValue() != null ? Timestamp.valueOf(field.getValue().atStartOfDay()) : null;
    }

    public void spatialQueryTabChange(Event event) {
    }

    public class InitException extends Exception {

    }
}
