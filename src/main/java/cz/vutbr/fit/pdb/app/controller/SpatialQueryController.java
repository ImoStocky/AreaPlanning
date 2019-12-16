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

/**
 * @author Imrich Štoffa
 *
 * Query controller for spatial data
 * Contains mechanisms to ask about spatial data with validtime period context
 * I needs to keed track of selected object on spatial canvas so to on fly update analytical functions computed on object
 */
public class SpatialQueryController implements MarkedChangeListener {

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

    /**
     * Prepare control elements and set up structures necessary to display spatial results
     */
    @FXML
    public void initialize() {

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

    /**
     * Calculate sum are of selected type at validtime instant
     * if selection is in place clip (spatial and operation) spatial objects with that selection and then calculate sum
     */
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

    /**
     * Retrieve clipping object if is available
     * @param actionEvent not used
     */
    @FXML
    public void onToggleSelection(ActionEvent actionEvent) {
        JGeometry filter = appController.getShapeFilter();
        if (filter!=null) {
            opSelection = filter;
        }
    }

    /**
     * Retrieve objects which interact with selected in requested way (that can be overlap, touch, contains, anyinteract)
     * and more, @see initialize of variable opInteractsInteractionBox for full list, results are calculated on data
     * in validtime period
     * @param actionEvent not used
     */
    @FXML
    public void onQueryObjectInteractionsWithType(ActionEvent actionEvent) {
        ObjectEntity.ObjectType t = opContainsTypeBox.getValue();

        try {
            List<ObjectEntity> res = op1.interacts(t, true, opInteractsInteractionBox.getValue(), AppController.getNow(), AppController.getVte());
            if (res!=null) {
                resContainsCnt.setText(res.size() + "");
                setResults(res);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    /**
     * Calcualte interactions of desired time between objects of two types, interactions within same oid are supressed,
     * in order for pair of shapes to interact their versions must be valid at same time.
     * @param actionEvent not used
     */
    @FXML
    public void onQueryInteracts(ActionEvent actionEvent) {
        try {
            List<ObjectEntity> res = ObjectEntity.interactions(opInteractsType1Box.getValue(), opInteractsType2Box.getValue(),
                    true, opInteractsInteractionBox.getValue(), appController.getNow(), appController.getVte());
            if (res != null) {
                resInteractsCnt.setText(res.size() + "");
                setResults(res);
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    /**
     * Handle the change of selected object, recalculate the nearest object of selected
     * and if second operand for distance was requested, use it to calculate distance between the pair
     * @param selectedObject newly selected object
     */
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

    /**
     * Select nearest shape to sellected, from all other in validtime period
     * (and valid at same instant as the selected object), display results on spatialCanvas
     * @param ae not used
     */
    @FXML public void onNearestTypeSel(ActionEvent ae) {
        if (opNearestOfTypeBox.getValue() != null && op1 != null) {
            List<ObjectEntity> l = new ArrayList<>();
            resNearestDistance.setText(String.format("%.2f", ObjectEntity.nearest(op1, opNearestOfTypeBox.getValue(), l, appController.getNow(),appController.getVte())));

            if (ae.getSource()==nearestBtn) {
                setResults(l);
            }
        }
    }

    /**
     * Clear observable list with results to stop showing shapes on spatial canvas
     * @param actionEvent not used
     */
    @FXML
    public void onClearResults(ActionEvent actionEvent) {
        qRViewData.clear();
        qRData.clear();
    }

    /**
     * Trigger expectation of second operand for distance calculation
     * @param ae not used
     */
    @FXML void onSelectSecond(ActionEvent ae) {
        watingSecondOperand = true;
    }

    /**
     * Process result of spatialQuery and prepare data to show in results table and shapes for spatialCanvas
     * @param res List of shapes that satisfied some spatial query
     */
    private void setResults(List<ObjectEntity> res) {
        List<ObjectEntityView> prep = new ArrayList<>();
        for (ObjectEntity o: res) {
            prep.add(new ObjectEntityView(o));
        }
        qRViewData.clear();
        qRViewData.addAll(prep);
        qRData.clear();
        qRData.addAll(res);
    }

    /**
     * Used to register list into SpatialEntity view
     * @return Observable list with query results
     */
    public ObservableList<ObjectEntity> getObservableResultSet() {
        return qRData;
    }
}
