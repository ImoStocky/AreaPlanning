package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.Entity;
import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.util.*;
import java.util.List;

import static cz.vutbr.fit.pdb.app.model.SDOFactory.assembleShape;
import static cz.vutbr.fit.pdb.app.model.SDOFactory.explodeShape;

/**
 * @author Imrich Štoffa
 * @author Silvester Lipjanes
 *
 * Purpose ot this compoenet is to control handling of shapes (map objects) on canvas moving, selecting, creation.
 * Calls persistence manager methods to synchronize content with database.
 * All things related to handling shapes happen here
 * View objects that deals with drawing routines is in view package, and is called SpatialView
 */

/**
 * Controllers which need to know about changes of selected object should connect to spatial controler using following
 * interface
 */
interface MarkedChangeListener {
    /**
     * Listeners should implement this function
     * @param selectedObject currently selected entity on canvas
     */
    void markedChanged(ObjectEntity selectedObject);
    //void selectionChanged(JGeometry selection);
}

/**
 * Main controller class
 * Purpose here is to manage spatial objects (polygons) on canvas and allow their manipulations, aslo mechnianism to
 * notify about changes of selected polygon for other controllers
 */
public class SpatialController {

    @FXML private AnchorPane root;
    @FXML private ComboBox<SDOFactory.sdoShape> newChoice;
    @FXML private ComboBox<SDOFactory.sdoShape> selTypeBox;
    @FXML private Label stateLabel;
    private AppController appController;

    PersistenceManager pm;
    SpatialView panel;

    List<ObjectEntity> temp;
    List<ObjectEntity> shapes; //This is actual state, when model is set, list is reset
    List<List<ObjectEntity>> model;

    List<Point2D> input;
    int marked;

    ObjectEntity editTarget;
    int editType;

    public SDOFactory.sdoShape newType;
    private List<MarkedChangeListener> mcListeners = new ArrayList<MarkedChangeListener>();
    public JGeometry selectionsShape;

    public void setAppController(AppController appController) {
        this.appController = appController;

        pm = appController.getPersistenceManager();
        /**
         * Repaint model on change
         */
        pm.getObservableShapes().addListener(new ListChangeListener<ObjectEntity>() {
            @Override
            public void onChanged(Change<? extends ObjectEntity> c) {
                setModel(pm.getObservableShapes());
                panel.repaint();
            }
        });

        setModel(pm.getObservableShapes());
        //shapes = pm.getObservableShapes();

        ObservableList<ObjectEntity> qRes = appController.getObservableResultSet();
        qRes.addListener(new ListChangeListener<ObjectEntity>() {
            @Override
            public void onChanged(Change<? extends ObjectEntity> c) {

                panel.repaint();
            }
        });

        addResultLayer(qRes);
    }


    @FXML
    public void setNewChoice(ActionEvent actionEvent) {
        newType = newChoice.getValue();
    }


    public void removeListeners() {
        mcListeners.clear();
    }

    /**
     * not used, instead there is observable list connected to the same variable
     */
    public void clearResultLayers() {
        panel.results = null;
    }

    /**
     * also not used
     * @param qRes List with results from query to show
     */
    public void addResultLayer(List<ObjectEntity> qRes) {
        panel.results=qRes;
    }

    /**
     * Getter for selection shape (indended for content clipping)
     * @return
     */
    public JGeometry getSelection() {
        return selectionsShape;
    }

    /**
     * Action modes for state machine that controls actions
     */
    enum ActionMode {
        VIEW, SELECT, EDIT_BEGIN, EDIT, EDIT_MOVE, NEW, DELETE, MOVE
    }

    ActionMode mode;

    public SpatialController() {
        super();
        panel = new SpatialView(500, 500);
        input = new LinkedList<Point2D>();

        initListeners();

        setModel(new ArrayList<ObjectEntity>());
        cancelMarked();

        temp = new LinkedList<ObjectEntity>();
        editTarget = null;
        mode = ActionMode.VIEW;

    }

    @FXML
    public void initialize() {
        newChoice.setItems(FXCollections.observableArrayList(SDOFactory.sdoShape.values()));
        setNewType(SDOFactory.sdoShape.RECT);
        selTypeBox.setItems(FXCollections.observableArrayList(SDOFactory.sdoShape.POLYGON, SDOFactory.sdoShape.CIRCLE, SDOFactory.sdoShape.RECT));
        selTypeBox.setValue(SDOFactory.sdoShape.POLYGON);
    }

    /**
     * All shapes in actual version of model are chcecked if the point either is inside of the shape of map object
     * or lies in close neighborhood (
     * for linestrings and points), function returns first index where match occured.
     * @param click Coordinates to decide about
     * @param shapes list of map objects to check
     * @return index of first match
     */
    public int selectShape(Point2D click, List<ObjectEntity> shapes) {
        int idx = -1; //Not found or none
        int tolerance = 5;
        ArrayList input = new ArrayList();
        input.add(click);
        JGeometry pt = SDOFactory.pointsTojGeometry(input, SDOFactory.sdoShape.POINT);
        for (ObjectEntity objC : shapes) {
            idx += 1;
            JGeometry obj = objC.getShape();
            try {
                switch (obj.getType()) {
                    case JGeometry.GTYPE_COLLECTION:
                    case JGeometry.GTYPE_POINT: {
                        Point2D component = obj.getJavaPoint();
                        if (Point2D.distance(component.getX(), component.getY(), click.getX(), click.getY()) < tolerance) {
                            return idx;
                        }
                        break;
                    }
                    case JGeometry.GTYPE_MULTIPOINT: {
                        Point2D[] objPoints = obj.getJavaPoints();
                        for (Point2D component : objPoints)
                            if (Point2D.distance(component.getX(), component.getY(), click.getX(), click.getY()) < tolerance) {
                                return idx;
                            }
                        break;
                    }
                    case JGeometry.GTYPE_MULTICURVE:
                    case JGeometry.GTYPE_CURVE:
                        if (obj.distance(pt, 0.1) < tolerance) {
                            return idx;
                        }
                        break;
                    default:
                        if (pt.isInside(obj, 0.1, "False")) {
                            setMarked(idx);
                            return idx;
                        }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        cancelMarked();
        return -1;
    }

    /**
     * Adds new map object into actualy used list
     * @see #pointsTojGeometry method
     * @param pt list of points to interpret
     * @param type as what type should be list of points interpreted
     */
    public void add(List<Point2D> pt, SDOFactory.sdoShape type) {
        shapes.add(new ObjectEntity(SDOFactory.pointsTojGeometry(pt, type)));
    }

    private MouseAdapter spatialMouseAd;
    private MouseMotionAdapter spatialMMotionAd;
    private KeyListener spatialKeyAd;

    /**
     * Connect mouse listeners to panel where drawing is happening
     * 1.st left click selects map object
     * successive clicks add points for possible interpretation for other actions and are drawn on canvas as polygon
     *
     * If dragging occurs when map object is selected objects shape will be translated according to direction of drag
     *
     * Actions are bounded to keys too
     * 'n' for new - requires points to be prepared (shape inputed from mouse)
     * 'e' for edit - requires selection, this changes mode to edit and explodes shape of map object into multipoint for editation by dragging
     * 'd' for delete - marks this object to delete, not that it remains in list until next commit
     * 's' for select - requires points to be prepared
     * 'enter' runs the by key selected action on actually present input
     * 'esc' dumps the changes and reloads map objects list
     * 'control enter' calls pushAll of persistence manager, essentially commiting changes to database
     */
    private void initListeners() {
        panel.addMouseListener( spatialMouseAd=
            new MouseAdapter() {

                @Override
                public void mousePressed(MouseEvent e) {
                    super.mousePressed(e);
                    //if(e.getClickCount()>1 && !e.isConsumed()) {
                        //Double click
                        //fire action
                    //    e.consume();
                    //    return;
                    //}
                    if (e.getButton() == MouseEvent.BUTTON3) {
                        //clean buffer
                        cancelMarked();
                        input.clear();
                    } else {
                        input.add(e.getPoint());
                        if (input.size()>1) {
                            drawInput();
                        } else {
                            setMarked(selectShape(input.get(0), shapes));
                            try {
                                System.out.printf("Object %d selected.\n", getMarked().getId());
                            } catch (Exception ex) {
                                System.err.println(ex.getMessage());
                            }
                        }
                    }
                    panel.repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    super.mouseReleased(e);
                    //System.out.println("Release");
                    if (mode == ActionMode.MOVE) {
                        input.clear();
                        setActionMode(ActionMode.VIEW);
                    }
                    if (mode == ActionMode.EDIT_MOVE) {
                        input.clear();
                        setActionMode(ActionMode.EDIT);
                    }
                }
                public void mouseEntered(MouseEvent e) {
                    panel.grabFocus();
                }
            }
        );

        panel.addMouseMotionListener(spatialMMotionAd = new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                //super.mouseDragged(e);
                //Point2D dPoint = new Point.Double(e.getX(), e.getY());
                switch (mode) {
                    case VIEW:
                    case MOVE:
                        setActionMode(ActionMode.MOVE);
                        input.add(e.getPoint());
                        ActionMove();
                        panel.repaint();
                        break;

                    case EDIT:
                    case EDIT_MOVE:
                        setActionMode(ActionMode.EDIT_MOVE);
                        input.add(e.getPoint());
                        ActionMove();
                        panel.repaint();
                        break;
                }
            }
        });


        panel.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { super.componentResized(e); }
        });

        panel.addKeyListener(spatialKeyAd = new KeyListener() {
            @Override public void keyTyped(KeyEvent e) { }
            @Override
            public void keyPressed(KeyEvent e) {
                //super.keyPressed(e);
                if (e.isControlDown()){
                    //While selecting use right buffer
                }
                switch (e.getKeyChar()) {
                    case 'n':
                        setActionMode(ActionMode.NEW);
                        break;
                    case 's':
                        setActionMode(ActionMode.SELECT);
                        break;
                    case 'e':
                        ActionEditBegin();
                        break;
                    case 'd':
                        setActionMode(ActionMode.DELETE);
                        break;
                    default:
                        int kcode=e.getKeyCode();
                        if (kcode==KeyEvent.VK_ESCAPE) {
                            ActionAbortChanges();
                        } else if (kcode==KeyEvent.VK_ENTER) {
                            if (e.isControlDown()) {
                                ActionCommit();
                            }
                            FireAction();
                        }
                }
            }

            @Override public void keyReleased(KeyEvent e) { }
        });
    }

    /**
     * Getter for panel where drawing occures
     * @return
     */
    public JPanel getView() {
        return panel;
    }

    /**
     * When list reference to map objects changes, theres need to call change model
     * @param shapes list with map objects to work with
     */
    public void setModel(List<ObjectEntity> shapes) {
        if (this.input!=null)
            this.input.clear();
        if (this.model!=null)
            this.model.clear();
        else {
            this.model = new LinkedList<List<ObjectEntity>>();
            this.panel.shapes = this.model;
        }

        this.mode = ActionMode.VIEW;

        this.model.add(shapes);
        this.shapes = shapes;
    }

    /**
     * Handle for selection action
     * selection shape contains jgeometry to select subregion for queries (for other controllers)
     */
    @FXML
    public void ActionSelect() {
        setActionMode(ActionMode.SELECT);

        if (input.size()>2) {
            selectionsShape = SDOFactory.pointsTojGeometry(input, selTypeBox.getValue());

            //appController.setShapeFilter(shp);
            drawInput(selTypeBox.getValue());
            //setModel(from new result);
        }
    }

    /**
     * Handle for new action
     * creates new map object from input and interprets it as specific type, selected in gui control panel.
     * New shape is added to model
     */
    @FXML
    public void ActionNew() {
        setActionMode(ActionMode.NEW);
        try {
            if (input.size() > 0) {

                JGeometry shp = SDOFactory.pointsTojGeometry(input, getNewType());

                ObjectEntity tmp = new ObjectEntity(shp);
                shapes.add(tmp);
                setMarked(shapes.indexOf(tmp));
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    /**
     * Hande for delete action
     * Marks selected object  validity will be changed
     */
    @FXML
    public void ActionDelete() {
        //run query to delete
        //Delete selection
        if (getMarked()!=null) {
            shapes.get(marked).setDeleted(true);
            //shapes.remove(marked);
            cancelMarked();
        }
    }

    /**
     * Handle for move action
     * Causes dragging of selected object.
     */
    public void ActionMove() {

        ObjectEntity shape = getMarked();
        if (shape!=null && input.size()>1) {

            shape.translate(input.get(input.size()-1).getX()-input.get(0).getX(),
                    input.get(input.size()-1).getY()-input.get(0).getY());
            //shapes.set(marked, dShape);
            setMarked(marked);

            Point2D tmp = input.get(input.size()-1);
            input.clear();
            input.add(tmp);
            //System.out.print(Thread.currentThread());
        }

        if (shape==null) {
            drawInput();
        }
        panel.repaint();
    }

    /**
     * State transition action, this transforms map objects shape into list of points for editing and changes to topmost
     * object layer so dragging and selecting can be applied.
     */
    public void ActionEditBegin() {
        if (mode!=ActionMode.EDIT && mode!=ActionMode.EDIT_MOVE) {
            if (getMarked()!=null) {
                setActionMode(ActionMode.EDIT);
                editTarget = getMarked();
                editType = editTarget.getShape().getType();
                cancelMarked();
                temp = shapes;
                shapes = explodeShape(editTarget);
                panel.shapes.add(shapes);
            } else {
                setActionMode(ActionMode.VIEW);
            }
        }
        panel.repaint();
    }

    /**
     * Takes the present topmost object layer with supposedly transformed point of original shape and re-builds the new
     * shape out of them interpreted as type of original shape. Also this consumes the topmost layer and resumes work on
     * on other shapes on canvas
     */
    public void ActionEdit() {
        if (editTarget!=null) {
            JGeometry tmp = assembleShape(shapes, editTarget.getShape());
            editTarget.setShape(tmp);
            panel.shapes.remove(shapes);
            shapes = temp;

            editTarget = null;
        }
        panel.repaint();
    }

    /**
     * Return or original state of canvas controller, special handling is required
     * when there was edit of shape pending
     */
    @FXML
    public void ActionAbort() {
        input.clear();

        if (mode == ActionMode.EDIT || mode==ActionMode.EDIT_MOVE) {
            panel.shapes.remove(shapes);
            shapes=temp;
        }

        cancelMarked();
        setActionMode(ActionMode.VIEW);
        panel.repaint();
    }

    /**
     * Synchronize changes with database
     */
    @FXML
    public void ActionCommit() {
        input.clear();

        cancelMarked();

        setActionMode(ActionMode.VIEW);

        pm.pushAll();
    }

    /**
     * Same as abort but also drop changes to model and resynch from database
     */
    @FXML
    public void ActionAbortChanges() {
        input.clear();
        ActionAbort();

        pm.pullAll();
        setModel(pm.getObservableShapes());
    }

    /**
     * Run action according to state of controller, usefull to connect action to enter keystroke
     */
    public void FireAction() {
        switch (mode){
            case SELECT:
               ActionSelect();
               break;
            case NEW:
                ActionNew();
                break;
            case EDIT:
                ActionEdit();
                break;
            case DELETE:
                ActionDelete();
                break;
        }
        setActionMode(ActionMode.VIEW);
    }

    /**
     * State transition function, some transitions are forbiden if whey would lead to inconsistent states
     * @param mode Action mode to transition to
     */
    public void setActionMode(ActionMode mode) {
        if (this.mode==ActionMode.EDIT_MOVE || this.mode==ActionMode.EDIT) {
            if (mode==ActionMode.EDIT_BEGIN) {
                return;
            } else if (mode==ActionMode.VIEW || mode==ActionMode.EDIT_MOVE || mode==ActionMode.EDIT) {
                this.mode=mode;
            }
        }
        this.mode = mode;
        Platform.runLater(() -> stateLabel.setText(this.mode.toString()));
    }

    /**
     * Setter function for marked object
     * We need to run later notify changes due to swing to javafx comunication
     * Also on select draw selection shape on canvas
     * @param marked index zo selectShape funkcie - platny v ramci modelu
     */
    public void setMarked(int marked) {
        int oldMarked = this.marked;
        this.marked = marked;
        panel.control.clear();
        if (marked>-1) {
            panel.control.add(shapes.get(marked).getShape());

            if(this.marked != oldMarked) {
                Platform.runLater(() -> notifyMarkedChanged());
            }
        }
    }

    /**
     * Call all registered listeners of marked change
     */
    private void notifyMarkedChanged() {
        for (MarkedChangeListener mcl : mcListeners)
            mcl.markedChanged(this.getMarked());
    }

    /**
     * Register handle on marked change for some controller
     */
    public void addListener(MarkedChangeListener toAdd) {
        mcListeners.add(toAdd);
    }

    /**
     * Getter for marked object
     * @return Instance of marked object
     */
    public ObjectEntity getMarked() {
        if (marked < 0) {
            return null;
        }
        return shapes.get(marked);
    }

    /**
     * Cancel maked object, reset relevant variables
     */
    public void cancelMarked() {
        panel.control.clear();
        this.marked = -1;
    }

    /**
     * Routine to draw input
     */
    public void drawInput() {
        if (mode == ActionMode.NEW) {
            drawInput(newType);
        }
        drawInput(SDOFactory.sdoShape.POLYGON);
    }


    public void drawInput(SDOFactory.sdoShape type) {

        panel.control.clear();
        if (input.size()>1) {
            panel.control.add(SDOFactory.pointsTojGeometry(input, type));
        }
    }

    /**
     * When setting interpretation type for ActionNew programically do this
     * @param type
     */
    public void setNewType(SDOFactory.sdoShape type) {
        newChoice.setValue(type);
        newType = type;
    }

    /**
     * Retrieve type for ActionNew shape interpretation
     * @return
     */
    public SDOFactory.sdoShape getNewType() {
        return newType;
    }
}
