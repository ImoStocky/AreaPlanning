package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ImageEntity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.Owner;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.collections.ObservableList;
import javafx.embed.swing.SwingNode;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import oracle.spatial.geometry.JGeometry;
import org.apache.ibatis.jdbc.ScriptRunner;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AppController implements  MarkedChangeListener {

    @FXML
    private TabPane rightTabPane;
    @FXML
    private BorderPane appPane;
    @FXML
    public TextField textOutputField;
    /************** tabs **************************/
    @FXML
    private Tab informationTab;
    @FXML
    private Tab ownershipTab;
    @FXML
    private Tab multimediaTab;
    @FXML
    private Tab filterTab;
    @FXML
    private Tab spatialQueryTab;

    @FXML
    VBox textOutputFieldPanel;

    @FXML
    private AnchorPane spatialPane;

    /************* nested controllers ***************/
    @FXML
    private OwnershipController ownershipTabPageController;
    @FXML
    private MultimediaController multimediaTabPageController;
    @FXML
    private InformationsController informationTabPageController;
    @FXML
    private FilterController filterTabPageController;

    @FXML
    private SpatialController spatialPaneController;
    @FXML
    private SpatialQueryController spatialQueryTabPageController;

    List<ObjectEntity> objectEntities;
    private ObjectEntity selectedObject = null;

    protected PersistenceManager pm;
    private static Timestamp vts;
    private static Timestamp vte;
    boolean sent = false;

    @FXML
    public void initialize() {

        appPane.setRight(rightTabPane);
        appPane.setLeft(spatialPane);
        appPane.setCenter(null);
        appPane.setBottom(textOutputFieldPanel);

        final SwingNode swingNode = new SwingNode();
        createAndSetSwingContent(swingNode);

        swingNode.setContent(spatialPaneController.getView());
        appPane.setCenter(swingNode);

        if (pm==null)
        pm = new PersistenceManager(); //!! must be ready before sending itself to controllers

        sendAppToNestedControllers();
        initMCListeners();


        try {
            //if(initObjects == true) {
            objectEntities = (List<ObjectEntity>) pm.pull(new ObjectEntity(null));
            spatialPaneController.setModel(objectEntities);
            //spatialPaneController.getView().repaint();
            ///}
        } catch (Exception e) {
            this.setTextOutputField("Error: Unable to initialize objects from database.");
        }
    }

    private void initMCListeners() {

        spatialPaneController.removeListeners();
        spatialPaneController.addListener(this);
        spatialPaneController.addListener(multimediaTabPageController);
        spatialPaneController.addListener(informationTabPageController);
        spatialPaneController.addListener(ownershipTabPageController);
        spatialPaneController.addListener(filterTabPageController);
        spatialPaneController.addListener(spatialQueryTabPageController);
    }

    public void sendAppToNestedControllers() {

        //Here order matters! due to observable list settings
        if (!sent) {
            pm.setAppController(this); //<contains observable lists
            spatialQueryTabPageController.setAppController(this); //<contains observable list
            spatialPaneController.setAppController(this); //will require query tab and pm ready
            multimediaTabPageController.setAppController(this);
            informationTabPageController.setAppController(this);
            ownershipTabPageController.setAppController(this);
            filterTabPageController.setAppController(this); //<contains observable list, req pm ready

            sent=true; //do not set again i guess
        }
    }

    private void createAndSetSwingContent(final SwingNode swingNode) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JPanel panel = new SpatialView(500, 500);
                swingNode.setContent(panel);
            }
        });
    }

    public void setTextOutputField(String message) {
        this.textOutputField.setText(message);
    }

    @Override
    public void markedChanged(ObjectEntity selectedObject) {
        this.selectedObject = selectedObject;
        setTextOutputField("Selected object with id " + spatialPaneController.getMarked().getId());
    }

    public void multimediaTabChange() {
        if (multimediaTab.isSelected()) {
            multimediaTabPageController.getMultimediaForObject();
        } //else nothing, you are leaving tab
    }

    public void informationTabChange() {
        if (informationTab.isSelected()) {
            informationTabPageController.getObjectInformations();
        } //else nothing, you are leaving tab
    }

    public void ownershipTabChange() {
        if (ownershipTab.isSelected()) {
            ownershipTabPageController.getOwnersForObject();
            ownershipTabPageController.setOwnershipDropdown();
        } //else nothing, you are leaving tab
    }

    public void filterTabChange() {
        if (filterTab.isSelected()) {
            // multimediaTabPageController.getMultimediaForObject();
        } //else nothing, you are leaving tab
    }

    public void spatialQueryTabChange(Event event) {
    }


    public int getSelectedTabIdx() {
        return rightTabPane.getSelectionModel().getSelectedIndex();
    }

    public static Timestamp getNow() {
        if (vts != null) {
            return vts;
        } else {
            return Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        }
    }

    public static Timestamp getFuture() {
        if (vte !=null) {
            return vte;
        } else
        return Timestamp.valueOf("9999-12-31 23:59:59");
    }

    public static Timestamp getVte() {
        if (vte!=null) {
            return vte;
        }
        return getNow();
    }

    public Timestamp getTimeFromField(DatePicker field) {
        return field.getValue() != null ? Timestamp.valueOf(field.getValue().atStartOfDay()) : null;
    }

    public void setValidTime(Timestamp vts, boolean reload) {
        pm.setValidTime(vts, reload);
        this.vts = vts;
        this.vte =  vts;
    }


    public void setTypeFilterArray(ObservableList<ObjectEntity.ObjectType> typeFilter) {
        pm.setTypeFilterArray(typeFilter);
    }

    public PersistenceManager getPersistenceManager() {
        return pm;
    }

    public ObservableList<ObjectEntity> getObservableResultSet() {
        return spatialQueryTabPageController.getObservableResultSet();
    }

    public JGeometry getShapeFilter() {
        return spatialPaneController.getSelection();
    }

    public void setValidInterval(Timestamp vts, Timestamp vte, boolean b) {
        pm.setValidInterval(vts, vte, b);
        this.vts = vts;
        this.vte = vte;
    }

    public class InitException extends Exception {
        @Override
        public String getMessage() {
            return "Error: Could not initialize model!\n" + super.getMessage();
        }
    }


    public void initModel(Connection conn) throws InitException {
        String query;
        try {
            ScriptRunner sr = new ScriptRunner(conn);
            FileReader input = new FileReader(getClass().getClassLoader().getResource("dbsource/Model.sql").getFile());
            BufferedReader br = new BufferedReader(input);

            sr.runScript(br);

            FileReader input2 = new FileReader(getClass().getClassLoader().getResource("dbsource/Procedures.sql").getFile());
            BufferedReader br2 = new BufferedReader(input2);

            boolean x;
            String tmp;
            query="";
            Statement st = conn.createStatement();
            while((tmp=br2.readLine())!=null) {
            //sr.runScript(br);
                if (tmp.equals("--%%")) {
                    x=st.execute(query);
                    query="";
                } else {
                    query += tmp + "\n";
                }
            }
            if(!query.equals(" ")) {
                setTextOutputField("Maybe missing some data, check custom delimiter !");
            }

            sr.runScript(br);

            insertImageEntities(conn);

        } catch (SQLException e) {
            setTextOutputField("Failed to init model! ://");
            System.err.println(e.getMessage());
            throw new InitException();
        } catch (FileNotFoundException e) {
            setTextOutputField("Could not find resource Model.sql");
            throw new InitException();
        } catch (Exception e) {
            System.err.println(e.getMessage());
            throw new InitException();
        }
    }

    private final String SUCCESSFUL_MSG = "@Action operation ended successfully.";
    private final String ERROR_MSG = "@Action operation failed!";

    public void setOutputAfterAction(int resultState, String actionType) {
        String success = SUCCESSFUL_MSG.replace("@Action", actionType);
        String error = ERROR_MSG.replace("@Action", actionType);

        setTextOutputField(resultState == 0 ? success : error);

    }


    public void insertImageEntities(Connection conn) throws Exception {
        try {
            if (pm==null)
                pm = new PersistenceManager();
            objectEntities = (List<ObjectEntity>) pm.pull(new ObjectEntity(null));
            int landNum = 1;
            int houseNum = 1;
            int pathNum = 1;
            int treesNum = 1;
            int waterareaNum = 1;
            int riverNum = 1;
            final List<ImageEntity> images = new ArrayList<>();
            for (ObjectEntity objectEntity: objectEntities ) {
                ObjectEntity.ObjectType type = objectEntity.getObject_type();
                ImageEntity img = new ImageEntity( -99, null, null, null, 1);
                switch (type) {
                    case HOUSE:
                        if(houseNum <= 12){
                            img = new ImageEntity(null, type.text+houseNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            houseNum++;
                        }
                        break;
                    case LAND:
                        if(landNum <= 2)  {
                            img = new ImageEntity(null, type.text+landNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            landNum++;
                        }
                        break;
                    case RIVER:
                        if(riverNum <= 3) {
                            img = new ImageEntity(null, type.text+riverNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            riverNum++;
                        }
                        break;
                    case PATH:
                        if(pathNum <= 4) {
                            img = new ImageEntity(null, type.text+pathNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            pathNum++;
                        }
                        break;
                    case TREES:
                        if(treesNum <= 1){
                            img = new ImageEntity(null, type.text+treesNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            treesNum++;
                        }
                        break;
                    case WATER_AREA:
                        if(waterareaNum <= 3){
                            img = new ImageEntity(null, type.text+waterareaNum, new Timestamp(System.currentTimeMillis()), objectEntity.getId());
                            waterareaNum++;
                        }
                        break;
                }
                if(img.getId() != -99){
                    images.add(img);
                }
            }
            // save to database
            for (ImageEntity image : images) {
                image.saveToDb(conn);
            }
            // set images
            for (ImageEntity image : images) {
                image.saveImageToDbFromFile(conn, "./images/" + image.getTitle() + ".jpg");
            }
            //conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
        } catch (Entity.NotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    /**
     * Helper method for finding objectEntity in list of object entities based on object_id
     * @param object_id
     * @return
     */
    private ObjectEntity findObjectInLst(int object_id) {
        for(ObjectEntity objectEntity : objectEntities) {
            if(objectEntity.getId() == object_id) {
                return objectEntity;
            }
        }
        return null;
    }


    public void addResultLayer(List<ObjectEntity> qRes) {
        spatialPaneController.addResultLayer(qRes);
    }

    public void clearResultLayers() {
        spatialPaneController.clearResultLayers();
    }

    @FXML void onReconnect(ActionEvent ae) {
        pm.reconnect();
    }

    void setConnection(Connection conn) {
        pm.setConnection(conn);
    }
}
