package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

public class OwnershipController implements MarkedChangeListener {
    @Override
    public void markedChanged(ObjectEntity selectedObject) {

    }

    public void addOwnership() {

    }

   /* ObservableList<CustomThing> data = FXCollections.observableArrayList();
        data.addAll(new CustomThing("Cheese", 123), new CustomThing("Horse", 456), new CustomThing("Jam", 789));

    final ListView<CustomThing> listView = new ListView<CustomThing>(data);
        listView.setCellFactory(new Callback<ListView<CustomThing>, ListCell<CustomThing>>() {
        @Override
        public ListCell<CustomThing> call(ListView<CustomThing> listView) {
            return new CustomListCell();
        }
    });

    StackPane root = new StackPane();
        root.getChildren().add(listView);
        primaryStage.setScene(new Scene(root, 200, 250));
        primaryStage.show();

    public void ownershipTabChange() {

        getOwnersForObject();
    }

    public void getOwnersForObject() {
        if(ownershipTab.isSelected()) {

        }

    }*/

}
