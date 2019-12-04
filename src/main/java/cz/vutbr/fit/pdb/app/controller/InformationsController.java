package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;

public class InformationsController implements MarkedChangeListener {


    @FXML private TextField titleTextField;
    @FXML private ComboBox typeComboBox;
    @FXML private DatePicker vFromField;
    @FXML private DatePicker vToField;
    @FXML private TextField areaField;
    @FXML private TextField lengthField;
    @FXML private TextField circuitField;
    private ObjectEntity selectedObject;
    private AppController appController;

    public void informationTabChange() {
        getObjectInformations();
    }
    ObservableList<String> objectTypeOptions =
            FXCollections.observableArrayList(
                    "land",
                    "house",
                    "path",
                    "trees",
                    "water area",
                    "river"
            );
    public void getObjectInformations() {

        typeComboBox.setItems(objectTypeOptions);
        initInformationTab();

        if(selectedObject != null){
            titleTextField.setText(selectedObject.getTitle());
            typeComboBox.getSelectionModel().select(selectedObject.getObject_type().text);
            vFromField.setValue(selectedObject.getVfrom() != null ? selectedObject.getVfrom().toLocalDateTime().toLocalDate() : null);
            vToField.setValue(selectedObject.getVto() != null ? selectedObject.getVto().toLocalDateTime().toLocalDate() : null);

        }
        else {
            setTextOutputField("Warning: Please select object!");
        }

    }
    private void initInformationTab() {
        titleTextField.setText(null);
        typeComboBox.getSelectionModel().select(0);
        vFromField.setValue(null);
        vToField.setValue(null);
        areaField.setText(null);
        lengthField.setText(null);
        circuitField.setText(null);
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;

    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    private void setTextOutputField(String text) {
        appController.setTextOutputField(text);
    }



}
