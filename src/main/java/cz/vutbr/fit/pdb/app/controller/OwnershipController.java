package cz.vutbr.fit.pdb.app.controller;

import com.sun.istack.internal.Nullable;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;

import cz.vutbr.fit.pdb.app.model.Owner;
import cz.vutbr.fit.pdb.app.model.Ownership;
import cz.vutbr.fit.pdb.app.view.OwnershipView;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.util.Callback;


import java.sql.Time;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

public class OwnershipController implements MarkedChangeListener {

    @FXML private ListView ownershipList;
    @FXML private TextField ownerFNameField;
    @FXML private TextField ownerSNameField;
    @FXML private TextField ownerAddrField;
    @FXML private DatePicker ownerFromField;
    @FXML private DatePicker ownerToField;
    @FXML private Button clearButton;
    @FXML private Button addButton;
    private ObjectEntity selectedObject;
    private AppController appController;
    boolean dataSelected = false;
    List<Ownership> ownershipLst;
    List<Owner> ownerLst;
    Ownership selectedOwnership;
    Owner selectedOwner;

    public void getOwnersForObject() {
        if( selectedObject != null && dataSelected == false) {
            initOwnershipPanel();
            ownerLst = new ArrayList<>();
            ownershipLst = new Ownership(-1, selectedObject.getOid(), null, null).tSelectByOid( appController.getNow());
            //String firstname, String surname, String address
            ObservableList<OwnershipView.OwnerListItem> data = FXCollections.observableArrayList();
            int index = 1;
            for ( Ownership ownership : ownershipLst) {
                Owner owner = new Owner(ownership.getOwner_fk() ,null, null, null).selectByOwnerId();
                ownerLst.add(owner);
                data.add(new OwnershipView.OwnerListItem(index , owner.getFirstname(), owner.getSurname(), owner.getAddress(),
                            ownership.getVfrom(), ownership.getVto(), ownership.getId(), owner.getId()));

                index++;
            }
            ownershipList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
                    clearButton.setDisable(false);
                    addButton.setDisable(true);
                    setSelectedOwnerFields((OwnershipView.OwnerListItem) newValue);
                }
            );
            ownershipList.setItems(data);
            ownershipList.setCellFactory( (ownershipList) -> new OwnershipView.OwnerListCell());
        }

    }

    private  Owner findOwnerInLst(int owner_id) {
        for(Owner owner : ownerLst) {
            if(owner.getId() == owner_id) {
                return owner;
            }
        }
        return null;
    }

    private  Ownership findOwnershipInLst(int ownership_id) {
        for(Ownership ownership : ownershipLst) {
            if(ownership.getId() == ownership_id) {
                return ownership;
            }
        }
        return null;
    }
    private void setSelectedOwnerFields(OwnershipView.OwnerListItem newValue){

        this.selectedOwner = findOwnerInLst(newValue.getOwner_id());
        this.selectedOwnership = findOwnershipInLst(newValue.getOwnership_id());
        this.ownerFNameField.setText(newValue.getFirstName());
        this.ownerSNameField.setText(newValue.getSureName());
        this.ownerAddrField.setText(newValue.getAddress());
        this.ownerFromField.setValue(newValue.getFromDate().toLocalDateTime().toLocalDate());
        this.ownerToField.setValue(newValue.getToDate() != null && !newValue.getToDate().equals(Timestamp.valueOf(String.format("9999-12-31 23:59:59"))) ?
                newValue.getToDate().toLocalDateTime().toLocalDate() : null);
    }

    private void initOwnershipPanel(){
        this.selectedOwnership = null;
        this.selectedOwner = null;
        this.ownerFNameField.setText(null);
        this.ownerSNameField.setText(null);
        this.ownerAddrField.setText(null);
        this.ownerFromField.setValue(null);
        this.ownerToField.setValue(null);
    }
    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        this.dataSelected = false;
        if(appController.getSelectedTabIdx() == 1 ) { //owners
            getOwnersForObject();
        }
    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }


    public void addOwnership() {
        if( selectedObject == null) {
            setTextOutputField("Please select object before inserting new record!");
            return;
        }
        if( selectedOwnership != null || selectedOwner != null) {
            setTextOutputField("Warning: Please clear fields before inserting new record!");
            return;
        }
        if(ownerFNameField.getText() == null && ownerSNameField.getText() == null && ownerAddrField.getText() == null){
            setTextOutputField("Error: Please fill owner fields.");
            return;
        }
        int newOwnershipId = -1;
        int newOwnerId = new Owner(ownerFNameField.getText(), ownerSNameField.getText(), ownerAddrField.getText()).insert();
        if( newOwnerId != -1) {
            newOwnershipId = new Ownership(
                    newOwnerId,
                    selectedObject.getOid(),
                    appController.getTimeFromField(ownerFromField) == null ? appController.getNow() : appController.getTimeFromField(ownerFromField),
                    appController.getTimeFromField(ownerToField) == null ? appController.getFuture() : appController.getTimeFromField(ownerToField) ).insert();
        }
        if ( newOwnerId != -1){
            setTextOutputField("Ownership successfully inserted.");
            getOwnersForObject();
        } else {
            setTextOutputField("Error: insert failed!");
        }
    }

    public void updateOwnership() {

    }

    public void deleteOwnership() {

    }

    public void clearOwnership() {
        addButton.setDisable(false);
        initOwnershipPanel();
    }

    private void setTextOutputField(String text) {
        appController.setTextOutputField(text);
    }


}
