package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Slider;

import java.net.URL;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class FilterController implements Initializable, MarkedChangeListener {
    private AppController appController;

    @FXML CheckBox land;
    @FXML CheckBox house;
    @FXML CheckBox water;
    @FXML CheckBox trees;
    @FXML CheckBox path;
    @FXML CheckBox river;
    @FXML DatePicker validTimePicker;
    @FXML Slider validTimeSlider;

    List<CheckBox> boxes;
    ObservableList<ObjectEntity.ObjectType> typeFilter;

    Timestamp minTimestamp = Timestamp.valueOf(String.format("2000-01-01 00:00:00"));

    @Override
    public void markedChanged(ObjectEntity selectedObject) {

    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }

    public void toggleFilterType(ActionEvent actionEvent) {
        for (CheckBox x: boxes) {
            ObjectEntity.ObjectType e = ObjectEntity.ObjectType.getEnum(x.getText().toLowerCase());
            if (x.isSelected()) {
                if (typeFilter.indexOf(e) > -1) {
                    typeFilter.add(e);
                }
            } else {
                typeFilter.remove(e);
            }
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        boxes = new ArrayList<CheckBox>();
        land.setText(ObjectEntity.ObjectType.LAND.text);
        boxes.add(land);
        house.setText(ObjectEntity.ObjectType.HOUSE.text);
        boxes.add(house);
        water.setText(ObjectEntity.ObjectType.WATER_AREA.text);
        boxes.add(water);
        trees.setText(ObjectEntity.ObjectType.TREES.text);
        boxes.add(trees);
        path.setText(ObjectEntity.ObjectType.PATH.text);
        boxes.add(path);
        river.setText(ObjectEntity.ObjectType.RIVER.text);
        boxes.add(river);

    }

    @FXML
    void setFilters() {

    }

    @FXML
    void setValidtimeFromBox() {

    }

    @FXML
    void setValidtimeFromSlider() {

    }
}
