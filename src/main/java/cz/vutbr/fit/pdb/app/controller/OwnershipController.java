package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.Owner;
import cz.vutbr.fit.pdb.app.model.Ownership;
import cz.vutbr.fit.pdb.app.view.OwnershipView;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Silvester Lipjanec
 * Controller takes care about data related to ownership and owners
 *
 */
public class OwnershipController implements MarkedChangeListener {

    @FXML private ListView ownershipList;
    @FXML private TextField ownerFNameField;
    @FXML private TextField ownerSNameField;
    @FXML private TextField ownerAddrField;
    @FXML private DatePicker utsField;
    @FXML private DatePicker uteField;
    @FXML private Button addButton;
    @FXML private ComboBox ownersDropdown;
    @FXML private DatePicker ownValidFromField;
    private ObjectEntity selectedObject;
    private AppController appController;

    boolean dataSelected = false;
    List<Ownership> ownershipLst;
    List<Owner> ownerLst;
    Ownership selectedOwnership;
    Owner selectedOwner;
    ObservableList<Owner> objectTypeOptions = FXCollections.observableArrayList();

    /**
     * Fill dropdown with ownerships which exist in database
     */
    public void setOwnershipDropdown() {
        Owner defaultOwner = new Owner(null,null,null);
        List<Owner> allOwners = defaultOwner.select();
        objectTypeOptions.clear();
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

    /**
     * Set text fields with data related to selected owner
     */
    private void setFieldsForSelectedOwner()  {
        ownerFNameField.setText(selectedOwner.getFirstname());
        ownerSNameField.setText(selectedOwner.getSurname());
        ownerAddrField.setText(selectedOwner.getAddress());
        ownerFNameField.setEditable(false);
        ownerSNameField.setEditable(false);
        ownerAddrField.setEditable(false);
    }

    /**
     * Call method for getting owners with set validity date
     */
    @FXML
    public void filterByValidity() {
        getOwnersForObject();
    }

    /**
     * Get ownerships and owners for selected object which are valid in particular period.
     * Create listView with ownership data.
     */
    public void getOwnersForObject() {

        if( selectedObject != null && dataSelected == false) {
            initOwnershipPanel();
            ownerLst = new ArrayList<>();
            ownershipLst = new Ownership(-1, selectedObject.getId(), null, null)
                    .tSelectByOid( appController.getTimeFromField(ownValidFromField));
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

    /**
     * Helper method for finding owner in list of owners based on owner_id
     * @param owner_id
     * @return
     */
    private  Owner findOwnerInLst(int owner_id) {
        for(Owner owner : ownerLst) {
            if(owner.getId() == owner_id) {
                return owner;
            }
        }
        return null;
    }

    /**
     * Helper method for findind ownership in list of ownerhips based on ownership_id
     * @param ownership_id
     * @return
     */
    private  Ownership findOwnershipInLst(int ownership_id) {
        for(Ownership ownership : ownershipLst) {
            if(ownership.getId() == ownership_id) {
                return ownership;
            }
        }
        return null;
    }

    /**
     * Set selected owner and ownership after selection in list.
     * Set related text fields with data related to selected ownership
     * @param newValue
     */
    private void setSelectedOwnerFields(OwnershipView.OwnerListItem newValue){

        this.selectedOwner = findOwnerInLst(newValue.getOwner_id());
        this.selectedOwnership = findOwnershipInLst(newValue.getOwnership_id());
        this.ownerFNameField.setText(newValue.getFirstName());
        this.ownerSNameField.setText(newValue.getSureName());
        this.ownerAddrField.setText(newValue.getAddress());

    }

    /**
     * Initialize text fields which takes place in ownership tab
     */
    private void initOwnershipPanel(){
        this.selectedOwner = null;
        this.ownerFNameField.setText(null);
        this.ownerSNameField.setText(null);
        this.ownerAddrField.setText(null);
        this.utsField.setValue(null);
        this.uteField.setValue(null);
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        this.ownersDropdown.setDisable(false);
        this.dataSelected = false;
        if(appController.getSelectedTabIdx() == 1 ) { //owners
            getOwnersForObject();
        }
    }

    /**
     * Set instance of AppController
     * @param appController
     */
    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    /**
     * Create new ownership with owner chosen from list of all owners or,
     * create new ownership with new owner when owner was not choose from the list.
     * New owner information are set by filled text fields.
     */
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
        int newOwnerId = getNewOwnership(selectedOwner);
        if( newOwnerId != -1) {
            Timestamp i_vts = appController.getTimeFromField(utsField) == null ? appController.getNow() : appController.getTimeFromField(utsField);
            Timestamp i_vte = appController.getTimeFromField(uteField) == null ? appController.getFuture() : appController.getTimeFromField(uteField);
            setOutputAfterAction( new Ownership(newOwnerId, selectedObject.getId(), i_vts, i_vte).tInsert(i_vts, i_vte), "Insert");
            getOwnersForObject();
        }
    }

    /**
     * Get id of selected owner or id of new owner when owner was not selected
     * @param selectedOwner
     * @return id of new owner
     */
    private int getNewOwnership(Owner selectedOwner) {
        int newOwnerId = -1;
        if( selectedOwner == null){
            newOwnerId = new Owner(ownerFNameField.getText(), ownerSNameField.getText(), ownerAddrField.getText()).insert();
        } else {
            newOwnerId = selectedOwner.getId();
        }
        return newOwnerId;
    }

    /**
     * Set new owner for selected ownership
     * Call temporal update of selected ownership with validity period given by
     * utsField (From date picker) and uteField (To date picker)
     */
    public void updateOwnership() {
        if( selectedOwnership != null) {
            selectedOwnership.setOwner_fk(getNewOwnership(selectedOwner));
            setOutputAfterAction( selectedOwnership.tUpdate(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField)), "Update");
            getOwnersForObject();
        } else {
            setTextOutputField("Please select ownership before update");
        }
    }

    /**
     * Call temporal delete of selected ownership with validity period given by
     * utsField (From date picker) and uteField (To date picker)
     */
    public void deleteOwnership() {
        if( selectedOwnership != null) {
            setOutputAfterAction( selectedOwnership.tDelete(appController.getTimeFromField(utsField), appController.getTimeFromField(uteField)), "Delete");
            getOwnersForObject();
        } else {
            setTextOutputField("Please select ownership before update");
        }
    }

    /**
     * Change editable properties for save button and text fields
     * Cancel selection of owner.
     * Call initialization for ownership panel
     */
    public void clearOwnership() {
        ownersDropdown.getSelectionModel().selectFirst();
        ownersDropdown.setDisable(false);
        ownerFNameField.setEditable(true);
        ownerSNameField.setEditable(true);
        ownerAddrField.setEditable(true);
        addButton.setDisable(false);
        initOwnershipPanel();
    }

    /**
     * Set text output field with text given by parameter
     * by calling method from appController
     */
    private void setTextOutputField(String text) {
        appController.setTextOutputField(text);
    }

    /**
     * Class for custom list items for ownership list.
     */
    public static class OwnerDropdownCell extends ListCell<Owner> {

        /**
         * Set list item into custom format based on Owner data
         * @param item Owner
         * @param empty
         */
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

    /**
     * Set output field by calling setOutputAfterAction from app controller.
     * @param resultState result of some action
     * @param actionType type of action from which result state was given
     */
    private void setOutputAfterAction(int resultState, String actionType) {
        appController.setOutputAfterAction(resultState, actionType);
    }
}
