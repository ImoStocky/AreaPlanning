package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;

public class FilterController implements MarkedChangeListener {
    private AppController appController;

    @Override
    public void markedChanged(ObjectEntity selectedObject) {

    }

    public void setAppController(AppController appController) {
        this.appController = appController;
    }
}
