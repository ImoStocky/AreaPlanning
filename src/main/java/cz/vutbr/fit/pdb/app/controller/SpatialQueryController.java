package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class SpatialQueryController implements Initializable, MarkedChangeListener {

    AppController appController;

    @FXML AnchorPane root;
    @FXML TextField op1Id;
    @FXML TextField op2Id;
    @FXML TextField resDistance;
    @FXML TextField resNearestDistance;
    @FXML TextField resSumArea;
    @FXML ChoiceBox<ObjectEntity.ObjectType> opContainsTypeBox;
    @FXML ChoiceBox<ObjectEntity.ObjectType> opSumAreaTypeBox;
    @FXML ChoiceBox<ObjectEntity.ObjectType> opInteractsType1Box;
    @FXML ChoiceBox<ObjectEntity.ObjectType> opInteractsType2Box;
    @FXML ChoiceBox<String> opInteractsInteractionBox;
    @FXML ToggleButton opSelectionToggle;

    @FXML TableColumn qRIds;
    @FXML TableColumn qRTitles;
    TableColumn qRShapes;

    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        opContainsTypeBox.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opSumAreaTypeBox.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opInteractsType1Box.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opInteractsType2Box.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));

        opInteractsInteractionBox.setItems(FXCollections.observableArrayList("TOUCH", "OVERLAPBDYDISJOINT",
                "OVERLAPBDYINTERSECT", "EQUAL", "INSIDE", "COVEREDBY", "CONTAINS", "COVERS", "ANYINTERACT", "ON"));

    }
    
    @FXML
    void querySum() {}

    public void toggleSelection(ActionEvent actionEvent) {
    }

    public void queryInteracts(ActionEvent actionEvent) {
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {

    }
}
