package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;

import cz.vutbr.fit.pdb.app.model.Owner;
import cz.vutbr.fit.pdb.app.model.Ownership;
import cz.vutbr.fit.pdb.app.view.OwnershipView;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.util.Callback;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class OwnershipController implements MarkedChangeListener {

    @FXML private ListView ownershipList;
    private ObjectEntity selectedObject;
    private AppController appController;





    public void getOwnersForObject() {
        if( selectedObject != null) {
            String defaultName = "unknown";
            String defaultAddress = "unknown";
            String defaultFromDate = "undefined";
            String defaultToDate = "undefined";
            List<Ownership> ownershipLst; //int owner_fk, int oid_fk, Timestamp vfrom, Timestamp vto
            List<Owner> ownerLst = new ArrayList<>();;
            ownershipLst = new Ownership(-1, selectedObject.getOid(), null, null).selectByOid();
            //String firstname, String surname, String address
            ObservableList<OwnershipView.OwnerListItem> data = FXCollections.observableArrayList();
            int index = 1;
            for ( Ownership ownership : ownershipLst) {
                Owner owner = new Owner(ownership.getOwner_fk() ,null, null, null).selectByOwnerId();
                String name = owner.getFirstname() + " " + owner.getSurname();
                String address = owner.getAddress() != null ? owner.getAddress() : defaultAddress;
                String fromDate = ownership.getVfrom() != null ? new SimpleDateFormat("dd/MM/yyyy").format(ownership.getVfrom()) : defaultFromDate;
                String toDate = ownership.getVto() != null && !ownership.getVto().equals(Timestamp.valueOf(String.format("9999-12-31 23:59:59"))) ?
                                            new SimpleDateFormat("dd/MM/yyyy").format(ownership.getVto()) : defaultToDate;
                name = name.trim() != "" ? name : defaultName;
                data.add(new OwnershipView.OwnerListItem(index ,name, address, fromDate, toDate));

                index++;
            }

            ownershipList.setItems(data);
            ownershipList.setCellFactory( (ownershipList) -> new OwnershipView.OwnerListCell());

        }

    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        if(appController.getSelectedTabIdx() == 1 ) { //owners
            getOwnersForObject();
        }
    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }


    public void addOwnership() {

    }


}
