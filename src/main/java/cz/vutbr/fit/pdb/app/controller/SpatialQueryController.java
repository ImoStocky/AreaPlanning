package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.view.ObjectEntityView;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import oracle.spatial.geometry.JGeometry;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ResourceBundle;

public class SpatialQueryController implements Initializable, MarkedChangeListener {

    AppController appController;

    @FXML TextField op1Id, resContainsCnt, resInteractsCnt, resDistance, resNearestDistance, resSumArea;
    @FXML ChoiceBox<ObjectEntity.ObjectType> opContainsTypeBox, opSumAreaTypeBox, opInteractsType1Box, opInteractsType2Box, opNearestOfTypeBox;
    @FXML ChoiceBox<String> opInteractsInteractionBox;
    @FXML ToggleButton opSelectionToggle;

    @FXML Button nearestBtn;

    @FXML
    TitledPane queriesPane;
    @FXML Accordion stack;
    @FXML TableView<ObjectEntityView> qRTable;
    TableColumn qRShapes;

    ObjectEntity op1;
    ObjectEntity op2;
    JGeometry opSelection;

    Boolean watingSecondOperand = false;

    ObservableList<ObjectEntity> qRData;
    ObservableList<ObjectEntityView> qRViewData;


    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        opContainsTypeBox.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opSumAreaTypeBox.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opInteractsType1Box.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opInteractsType2Box.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));
        opNearestOfTypeBox.setItems(FXCollections.observableArrayList(ObjectEntity.ObjectType.values()));

        opInteractsInteractionBox.setItems(FXCollections.observableArrayList("TOUCH", "OVERLAPBDYDISJOINT",
                "OVERLAPBDYINTERSECT", "EQUAL", "INSIDE", "COVEREDBY", "CONTAINS", "COVERS", "ANYINTERACT", "ON"));

        opContainsTypeBox.setValue(ObjectEntity.ObjectType.HOUSE);
        opSumAreaTypeBox.setValue(ObjectEntity.ObjectType.HOUSE);
        opInteractsType1Box.setValue(ObjectEntity.ObjectType.HOUSE);
        opInteractsType2Box.setValue(ObjectEntity.ObjectType.LAND);
        opNearestOfTypeBox.setValue(ObjectEntity.ObjectType.RIVER);
        opInteractsInteractionBox.setValue("ANYINTERACT");

        stack.setExpandedPane(queriesPane);

        qRTable.setEditable(false);
        TableColumn cId = new TableColumn("ID");
        cId.setCellValueFactory(new PropertyValueFactory<ObjectEntityView, Integer>("id"));
        TableColumn cTitle = new TableColumn("Title");
        cTitle.setCellValueFactory( new PropertyValueFactory<ObjectEntityView, String>("title"));
        TableColumn cType = new TableColumn("type");
        cType.setCellValueFactory(new PropertyValueFactory<ObjectEntityView, String>("type"));
        qRTable.getColumns().addAll(cId, cTitle, cType);
        qRData = FXCollections.observableArrayList();
        qRTable.setItems(qRViewData=FXCollections.observableArrayList());
    }
    
    @FXML
    public void onQuerySum() {
        double area;
        if (opSelectionToggle.isSelected()) {
            area = ObjectEntity.sumArea(opSelection, opSumAreaTypeBox.getValue(), AppController.getNow());
        } else {
            area = ObjectEntity.sumArea(opSumAreaTypeBox.getValue(), AppController.getNow());
        }
        resSumArea.setText(String.format("%.2f",area));
    }

    @FXML
    public void onToggleSelection(ActionEvent actionEvent) {
        JGeometry filter = appController.getShapeFilter();
        if (filter!=null) {
            opSelection = filter;
        }

    }

    @FXML
    public void onQueryContains(ActionEvent actionEvent) {
        ObjectEntity.ObjectType t = opContainsTypeBox.getValue();

        try {
            List<ObjectEntity> res = op1.interacts(t, true, opInteractsInteractionBox.getValue(), AppController.getNow());
            if (res!=null) {
                resContainsCnt.setText(res.size() + "");
                setResults(res);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    @FXML
    public void onQueryInteracts(ActionEvent actionEvent) {
        try {
            List<ObjectEntity> res = ObjectEntity.interactions(opInteractsType1Box.getValue(), opInteractsType2Box.getValue(),
                    true, opInteractsInteractionBox.getValue(), appController.getNow(), appController.getFuture());
            if (res != null) {
                resInteractsCnt.setText(res.size() + "");
                setResults(res);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        if (selectedObject != null) {

            if (watingSecondOperand && op1!=null) {
                op2 = selectedObject;
                resDistance.setText(String.format("%.2f", ObjectEntity.distance(op1, op2)));
                watingSecondOperand = false;
            } else {
                op1Id.setText(String.format("%d", selectedObject.getId()));
                op1 = selectedObject;

                onNearestTypeSel(new ActionEvent());
            }
        }
    }

    @FXML public void onNearestTypeSel(ActionEvent ae) {
        if (opNearestOfTypeBox.getValue() != null && op1 != null) {
            List<ObjectEntity> l = new ArrayList<>();
            ObjectEntity tmp = new ObjectEntity(null);
            resNearestDistance.setText(String.format("%.2f", ObjectEntity.nearest(op1, opNearestOfTypeBox.getValue(), tmp)));
            if (!tmp.isNew()) {
                l.add(tmp);
            }
            if (ae.getSource()==nearestBtn) {
                setResults(l);
            }
        }
    }

    @FXML
    public void onClearResults(ActionEvent actionEvent) {
        qRViewData.clear();
        qRData.clear();
    }

    @FXML void onSelectSecond(ActionEvent ae) {
        watingSecondOperand = true;
    }

    private void setResults(List<ObjectEntity> res) {
        List<ObjectEntityView> prep = new ArrayList<>();
        for (ObjectEntity o: res) {
            prep.add(new ObjectEntityView(o));
        }
        qRViewData.clear();
        qRViewData.addAll(prep); //This is stupid now i have two lists
        qRData.clear();
        qRData.addAll(res);
        //qRTable.setItems(data);
    }

    public ObservableList<ObjectEntity> getObservableResultSet() {
        return qRData;
    }
}
