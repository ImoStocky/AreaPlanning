package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;

import java.awt.event.ActionEvent;
import java.sql.Time;
import java.sql.Timestamp;

import static java.lang.Math.round;

public class InformationsController implements MarkedChangeListener {


    @FXML private TextField titleTextField;
    @FXML private ComboBox<ObjectEntity.ObjectType> typeComboBox;
    @FXML private DatePicker vFromField;
    @FXML private DatePicker vToField;
    @FXML private TextField areaField;
    @FXML private TextField lengthField;
    //@FXML private TextField circuitField;
    @FXML private DatePicker utsField;
    @FXML private DatePicker uteField;
    @FXML private TableView ordinates;
    private ObjectEntity selectedObject;
    private AppController appController;

    public void informationTabChange() {
        getObjectInformations();
    }

    ObservableList<ObjectEntity.ObjectType> objectTypeOptions =
            FXCollections.observableArrayList(ObjectEntity.ObjectType.values());

    public void getObjectInformations() {

        typeComboBox.setItems(objectTypeOptions);
        initInformationTab();

        if(selectedObject != null){
            titleTextField.setText(selectedObject.getTitle());
            typeComboBox.setValue(selectedObject.getObject_type());
            vFromField.setValue(selectedObject.getVfrom() != null ? selectedObject.getVfrom().toLocalDateTime().toLocalDate() : null);
            vToField.setValue(selectedObject.getVto() != null ? selectedObject.getVto().toLocalDateTime().toLocalDate() : null);
            try {
                areaField.setText(String.format("%.2f",selectedObject.area()));
                lengthField.setText(String.format("%.2f",selectedObject.length()));
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }

            //ordinates.setItems();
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
        //circuitField.setText(null);
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        getObjectInformations();
    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    private void setTextOutputField(String text) {
        if (appController != null)
            appController.setTextOutputField(text);
    }

    @FXML
    public void tUpdateObject() {
        if(selectedObject != null) {
            selectedObject.setTitle(titleTextField.getText());
            selectedObject.setObject_type((ObjectEntity.ObjectType)typeComboBox.getValue());
            setOutputAfterAction( selectedObject.tUpdate(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField)), "Update");
        }else {
            setTextOutputField("Warning: Please select object!");
        }
    }

    @FXML
    public void tDeleteObject() {
        if( selectedObject != null) {
            setOutputAfterAction(selectedObject.tDelete(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField)), "Delete");
        } else {
            setTextOutputField("Warning: Please select object!");
        }
    }


    private void setOutputAfterAction(int resultState, String actionType) {
        appController.setOutputAfterAction(resultState, actionType);
    }

    @FXML void onSetTitle() {
        if (selectedObject!=null) {
            selectedObject.setTitle(titleTextField.getText());
        }
    }

    @FXML void onSetType() {
        if (selectedObject!=null) {
            selectedObject.setObject_type(typeComboBox.getValue());
        }
    }

    @FXML void onSetVF() {
        if (selectedObject!=null) {
            selectedObject.setVfrom(Timestamp.valueOf(vFromField.getValue().toString()));
        }
    }

    @FXML void onSetVT() {
        if (selectedObject!=null) {
            selectedObject.setVto(Timestamp.valueOf(vToField.getValue().toString()));
        }
    }
}
