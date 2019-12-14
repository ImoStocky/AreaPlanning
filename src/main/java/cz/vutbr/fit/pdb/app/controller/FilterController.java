package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FilterController implements MarkedChangeListener {

    AppController appController;

    @FXML CheckBox land;
    @FXML CheckBox house;
    @FXML CheckBox water;
    @FXML CheckBox trees;
    @FXML CheckBox path;
    @FXML CheckBox river;
    @FXML DatePicker validTimePicker;
    @FXML DatePicker validEndTimePicker;
    @FXML CheckBox endEnable;
    @FXML Slider validTimeSlider;
    @FXML ToggleButton filterToggle;

    List<CheckBox> boxes;
    ObservableList<ObjectEntity.ObjectType> typeFilter;

    Timestamp currentTime = AppController.getNow();
    Timestamp minTimestamp = Timestamp.valueOf("2000-01-01 00:00:00");
    Timestamp maxTimestamp = Timestamp.valueOf("2040-01-01 00:00:00");

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        ;
    }

    public void setAppController(AppController appController) {
        this.appController = appController;
        appController.setTypeFilterArray(typeFilter);
    }

    public void toggleFilterType(ActionEvent actionEvent) {
        if (boxes.contains(actionEvent.getSource())) {
            CheckBox x = boxes.get(boxes.indexOf(actionEvent.getSource()));
            ObjectEntity.ObjectType y = ObjectEntity.ObjectType.getEnum(x.getText());
            if (x.isSelected()) {
                if (!typeFilter.contains(y)) {
                    typeFilter.add(y);
                }
            } else {
                typeFilter.remove(y);
            }
        }
        /*for (CheckBox x: boxes) {
            ObjectEntity.ObjectType e = ObjectEntity.ObjectType.getEnum(x.getText().toLowerCase());
            if (x.isSelected()) {
                if (typeFilter.indexOf(e) > -1) {
                    typeFilter.add(e);
                }
            } else {
                typeFilter.remove(e);
            }
        }*/
    }

    @FXML
    public void initialize() {
        validTimeSlider.setMin(minTimestamp.getTime());
        validTimeSlider.setMax(maxTimestamp.getTime());
        validTimeSlider.setMajorTickUnit(3600*24); //Milliseconds in day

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

        for (CheckBox bx:boxes) {
            bx.setSelected(true);
        }

        typeFilter = FXCollections.observableArrayList(ObjectEntity.ObjectType.values());
        endEnable.setSelected(false);
        validEndTimePicker.setDisable(true);
        validTimePicker.setValue(AppController.getNow().toLocalDateTime().toLocalDate());
        validEndTimePicker.setValue(maxTimestamp.toLocalDateTime().toLocalDate());

    }

    @FXML
    void setFilters(ActionEvent ae) {
        if (filterToggle.isSelected()) {
            if (!endEnable.isSelected()) {
                appController.setValidTime(currentTime, true);
            } else if (currentTime.getTime() <=
                    Timestamp.valueOf(validEndTimePicker.getValue().toString()+" 00:00:00").getTime())
            {
                appController.setValidInterval(currentTime,
                        Timestamp.valueOf(validEndTimePicker.getValue().toString()+" 00:00:00"),
                        true);
            } else {
                appController.setTextOutputField("VTO is smaller then VFROM! Not setting temporal filter");
            }

        } else if (ae.getSource() == filterToggle){
            appController.setValidInterval(null, null, true);
        }
    }

    @FXML
    void setValidTimeFromBox() {
        LocalDate val = validTimePicker.getValue();
        currentTime = Timestamp.valueOf(val.toString()+" 00:00:00");
        //float pos = ((currentTime.getTime() - minTimestamp.getTime()) /(float) (maxTimestamp.getTime()-minTimestamp.getTime()));
        validTimeSlider.setValue(currentTime.getTime());

        setFilters(new ActionEvent());
    }

    @FXML
    void setValidTimeFromSlider() {
        LocalDate val = new Timestamp((long)(validTimeSlider.getValue())).toLocalDateTime().toLocalDate();
        validTimePicker.setValue(val);
        currentTime = new Timestamp((long)validTimeSlider.getValue());

        setFilters(new ActionEvent());
    }

    @FXML
    void onEndEnable() {
        if (endEnable.isSelected()) {
            validEndTimePicker.setDisable(false);
            //validEndTimePicker.setValue(maxTimestamp.toLocalDateTime().toLocalDate());
        } else
            validEndTimePicker.setDisable(true);

        setFilters(new ActionEvent());
    }
}
