package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.Timestamp;

/**
 * @author Silvester Lipjanec
 * Controller for data related to objects
 */
public class InformationsController implements MarkedChangeListener {

    @FXML private TextField titleTextField;
    @FXML private ComboBox<ObjectEntity.ObjectType> typeComboBox;
    @FXML private DatePicker vFromField;
    @FXML private DatePicker vToField;
    @FXML private TextField areaField;
    @FXML private TextField lengthField;
    @FXML private DatePicker utsField;
    @FXML private DatePicker uteField;
    @FXML private TableView ordinates;
    @FXML private TextField countOwnersField;

    private ObjectEntity selectedObject;
    private AppController appController;

    public void informationTabChange() {
        getObjectInformations();
    }

    ObservableList<ObjectEntity.ObjectType> objectTypeOptions =
            FXCollections.observableArrayList(ObjectEntity.ObjectType.values());

    /**
     * Initialize information tab first.
     * Fill in fields related to information about selected object
     */
    public void getObjectInformations() {

        typeComboBox.setItems(objectTypeOptions);
        initInformationTab();
        selectCount();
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

    /**
     * Initialize fields which takes place in information panel
     */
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

    /**
     * Set instance of AppController
     * @param appController
     */
    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    /**
     * Set output field by calling method from appController to text given as parameter
     * @param text
     */
    private void setTextOutputField(String text) {
        if (appController != null)
            appController.setTextOutputField(text);
    }

    /**
     * Set new data to selected object
     * Call temporal update of selected object with validity period given by
     * utsField (From date picker) and uteField (To date picker)
     */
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

    /**
     * Call temporal delete of selected object with validity period given by
     * utsField (From date picker) and uteField (To date picker)
     */
    @FXML
    public void tDeleteObject() {
        if( selectedObject != null) {
            setOutputAfterAction(selectedObject.tDelete(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField)), "Delete");
        } else {
            setTextOutputField("Warning: Please select object!");
        }
    }

    /**
     * Set output field by calling setOutputAfterAction from app controller.
     * @param resultState result of some action
     * @param actionType type of action from which result state was given
     */
    private void setOutputAfterAction(int resultState, String actionType) {
        appController.setOutputAfterAction(resultState, actionType);
    }

    /**
     * Set title field based on selected object
     */
    @FXML void onSetTitle() {
        if (selectedObject!=null) {
            selectedObject.setTitle(titleTextField.getText());
        }
    }

    /**
     * Set object type field based on selected object
     */
    @FXML void onSetType() {
        if (selectedObject!=null) {
            selectedObject.setObject_type(typeComboBox.getValue());
        }
    }

    /**
     * Set validity from field based on selected object
     */
    @FXML void onSetVF() {
        if (selectedObject!=null) {
            selectedObject.setVfrom(Timestamp.valueOf(vFromField.getValue().toString()));
        }
    }

    /**
     * Set validity to field based on selected object
     */
    @FXML void onSetVT() {
        if (selectedObject!=null) {
            selectedObject.setVto(Timestamp.valueOf(vToField.getValue().toString()));
        }
    }

    /**
     * Temporal query for selection number of owners
     */
    @FXML
    void selectCount() {
        int count = selectedObject.numberOfOwners(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField));
        this.countOwnersField.setText(String.valueOf(count));
    }
}
