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
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Callback;


import java.net.URL;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;

public class OwnershipController implements MarkedChangeListener, Initializable {

    @FXML private ListView ownershipList;
    @FXML private TextField ownerFNameField;
    @FXML private TextField ownerSNameField;
    @FXML private TextField ownerAddrField;
    @FXML private DatePicker ownerFromField;
    @FXML private DatePicker ownerToField;
    @FXML private Button clearButton;
    @FXML private Button addButton;
    @FXML private ComboBox ownersDropdown;
    private ObjectEntity selectedObject;
    private AppController appController;

    boolean dataSelected = false;
    List<Ownership> ownershipLst;
    List<Owner> ownerLst;
    Ownership selectedOwnership;
    Owner selectedOwner;
    ObservableList<Owner> objectTypeOptions = FXCollections.observableArrayList();

    public void setOwnershipDropdown(){
        Owner defaultOwner = new Owner(null,null,null);
        List<Owner> allOwners = defaultOwner.select();
        objectTypeOptions.add(defaultOwner);
        objectTypeOptions.addAll(allOwners);

         ownersDropdown.getSelectionModel().selectedItemProperty().addListener((observable, oldValue,newValue) -> {
             selectedOwner = (Owner)newValue;
             setFieldsForSelectedOwner();
             selectedOwner = selectedOwner.getId() == -1 ? null : selectedOwner;
         }
        );
        ownersDropdown.setItems(objectTypeOptions);
        ownersDropdown.setButtonCell(new OwnerDropdownCell());
        ownersDropdown.setCellFactory( (ownersList) -> new OwnerDropdownCell());

    }
    private void setFieldsForSelectedOwner()  {
        ownerFNameField.setText(selectedOwner.getFirstname());
        ownerSNameField.setText(selectedOwner.getSurname());
        ownerAddrField.setText(selectedOwner.getAddress());
        ownerFNameField.setEditable(false);
        ownerSNameField.setEditable(false);
        ownerAddrField.setEditable(false);
    }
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
                    ownersDropdown.setDisable(true);
                    addButton.setDisable(true);
                    if(newValue !=  null) {
                        setSelectedOwnerFields((OwnershipView.OwnerListItem) newValue);
                    }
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
        if(ownerFNameField.getText() == null && ownerSNameField.getText() == null && ownerAddrField.getText() == null){
            setTextOutputField("Error: Please fill owner fields.");
            return;
        }
        int newOwnershipId = -1;
        int newOwnerId = -1;
        if( selectedOwner == null){
            newOwnerId = new Owner(ownerFNameField.getText(), ownerSNameField.getText(), ownerAddrField.getText()).insert();
        } else {
            newOwnerId = selectedOwner.getId();
        }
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
        if( selectedOwnership != null) {
            selectedOwnership.tUpdate(appController.getNow());
            getOwnersForObject();
        } else {
            setTextOutputField("Please select ownership before update");
        }
    }

    public void deleteOwnership() {
        if( selectedOwnership != null) {
            selectedOwnership.tDelete(appController.getNow());
            getOwnersForObject();
        } else {
            setTextOutputField("Please select ownership before update");
        }
    }

    public void clearOwnership() {
        ownersDropdown.getSelectionModel().selectFirst();
        ownersDropdown.setDisable(false);
        ownerFNameField.setEditable(true);
        ownerSNameField.setEditable(true);
        ownerAddrField.setEditable(true);
        addButton.setDisable(false);
        initOwnershipPanel();
    }

    private void setTextOutputField(String text) {
        appController.setTextOutputField(text);
    }


    @Override
    public void initialize(URL location, ResourceBundle resources) {

    }


    public static class OwnerDropdownCell extends ListCell<Owner> {

        @Override
        protected void updateItem(Owner item, boolean empty) {
            super.updateItem(item, empty);
            if (item != null && !empty) { // <== test for null item and empty parameter
                String id = item.getId() == -1 ? "" : String.valueOf(item.getId());
                String firstName = item.getFirstname() == null ? "" : item.getFirstname();
                String surename = item.getSurname() == null ? "" : item.getSurname();
               setText(id +" " + firstName+" "+ surename);
            } else {
                setText(null);
            }
        }
    }

}
