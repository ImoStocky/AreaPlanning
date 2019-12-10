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

    public AnchorPane spatialQueryTabController;
    @FXML private TabPane rightTabPane;
    @FXML private BorderPane appPane;
    @FXML public TextField textOutputField;
    /************** tabs **************************/
    @FXML private Tab informationTab;
    @FXML private Tab ownershipTab;
    @FXML private Tab multimediaTab;
    @FXML private Tab filterTab;
    @FXML private Tab spatialQueryTab;

    @FXML private AnchorPane spatialPane;

    /************* nested controllers ***************/
    @FXML private OwnershipController ownershipTabPageController;
    @FXML private MultimediaController multimediaTabPageController;
    @FXML private InformationsController informationTabPageController;
    @FXML private FilterController filterTabPageController;

    @FXML private SpatialController spatialPaneController;
    @FXML private SpatialQueryController spatialQueryTabPageController;



    List<ObjectEntity> objectEntities;
    private ObjectEntity selectedObject = null;
    protected PersistenceManager pm;

    @FXML
    public void initialize() {
        pm = new PersistenceManager();
    }


    public void initializeSpatialPane(Connection dbc, boolean initObjects) {

        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);
        initMCListeners();


        swingNode.setContent(spatialPaneController.getView());
        try {
            //if(initObjects == true) {
                objectEntities = (List<ObjectEntity>) pm.pull(new ObjectEntity(null));
                spatialPaneController.setModel(objectEntities);
                spatialPaneController.getView().repaint();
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
        appPane.setLeft(spatialPane);
        appPane.setCenter(null);
        appPane.setBottom(textOutputField);
    }

    private void initMCListeners() {
        spatialPaneController.addListener(this);
        spatialPaneController.addListener(multimediaTabPageController);
        spatialPaneController.addListener(informationTabPageController);
        spatialPaneController.addListener(ownershipTabPageController);
        spatialPaneController.addListener(filterTabPageController);
        spatialPaneController.addListener(spatialQueryTabPageController);

    }

    private void sendAppToNestedControllers(){

        multimediaTabPageController.setAppController(this);
        informationTabPageController.setAppController(this);
        ownershipTabPageController.setAppController(this);
        filterTabPageController.setAppController(this);
        spatialQueryTabPageController.setAppController(this);
        spatialPaneController.setAppController(this);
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
        setTextOutputField("Selected object with id "+ spatialPaneController.getMarked().getId());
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

    public static Timestamp getNow() {
        return new Timestamp(System.currentTimeMillis());
    }

    public static Timestamp getFuture() {
        return Timestamp.valueOf(String.format("9999-12-31 23:59:59"));
    }

    public Timestamp getTimeFromField(DatePicker field) {
        return field.getValue() != null ? Timestamp.valueOf(field.getValue().atStartOfDay()) : null;
    }

    public void spatialQueryTabChange(Event event) {
    }

    public class InitException extends Exception {
    }
}
