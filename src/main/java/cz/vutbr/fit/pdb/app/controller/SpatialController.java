package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.ObjectEntity;
import cz.vutbr.fit.pdb.app.model.SDOFactory;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.List;

public class SpatialController {

    SpatialView panel;

    List<ObjectEntity> temp;
    List<ObjectEntity> shapes; //This is actual state, when model is set, list is reset
    List<List<ObjectEntity>> model;

    List<Point2D> input;
    int marked;

    ObjectEntity editTarget;
    int editType;

    public SDOFactory.sdoShape newType;
    //To define action transitions - behaviour will be described by some kind of graph ?j
    enum ActionMode {
        VIEW, SELECT, EDIT_BEGIN, EDIT, EDIT_MOVE, NEW, DELETE, MOVE
    }

    ActionMode mode;

    public SpatialController() {
        panel = new SpatialView(500,500);
        input = new LinkedList<Point2D>();

        initListeners();

        setModel(new ArrayList<ObjectEntity>());
        cancelMarked();

        temp = new LinkedList<ObjectEntity>();
        editTarget = null;
        mode = ActionMode.VIEW;
        setNewType(SDOFactory.sdoShape.CIRCLE);
    }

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


//should probably be inside sdo factory of shape specific object as methods
    private List<ObjectEntity> explodeShape(ObjectEntity shape) {
        //toEdit = new Pair(editing, shapes.get(editing));
        List editLayer = new LinkedList<ObjectEntity>();
        double[] pts = shape.getShape().getOrdinatesArray(); //TODO:Bad thing to do?
        List tmp = new ArrayList<Point2D>();
        for (int idx = 0; idx < pts.length-1; idx+=2) {
            tmp.clear();
            tmp.add(new Point2D.Double(pts[idx],pts[idx+1]));
            editLayer.add(new ObjectEntity(SDOFactory.pointsTojGeometry(tmp, SDOFactory.sdoShape.POINT)));
        }
        return editLayer;
    }

    private ObjectEntity assembleShape(List<ObjectEntity> shapes, int JGType) {
        List tmp = new ArrayList<Point2D>();
        for (ObjectEntity pt:shapes) {
            if (pt.getShape().getType() == JGeometry.GTYPE_POINT) {
                tmp.add(pt.getShape().getJavaPoint());
            }
        }
        //TODO: make better mapping of JGType to sdoShapes or make new translation functio which can handle \
        // all the things that JGeometry to shape can convet
        JGeometry obj = SDOFactory.pointsTojGeometry(tmp, SDOFactory.whatShape(JGType));
        return new ObjectEntity(obj);
    }

    public void add(List<Point2D> pt, SDOFactory.sdoShape type) {
        shapes.add(new ObjectEntity(SDOFactory.pointsTojGeometry(pt, type)));
    }

    private MouseAdapter spatialMouseAd;
    private MouseMotionAdapter spatialMMotionAd;
    private KeyListener spatialKeyAd;

    private void initListeners() {

        panel.addMouseListener( spatialMouseAd=
            new MouseAdapter() {

                @Override
                public void mousePressed(MouseEvent e) {
                    super.mousePressed(e);
                    if(e.getClickCount()>1 && !e.isConsumed()) {
                        //Double click
                        //fire action
                        e.consume();
                        return;
                    }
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
                        setActionMode(ActionMode.EDIT_BEGIN);
                        ActionEditBegin();
                        break;
                    case 'd':
                        setActionMode(ActionMode.DELETE);
                        break;
                    default:
                        int kcode=e.getKeyCode();
                        if (kcode==KeyEvent.VK_ESCAPE) {
                            ActionAbort();
                        } else if (kcode==KeyEvent.VK_ENTER) {
                            if (e.isControlDown()) {
                                ActionCommit();
                            }
                            FireAction();
                        }
                }
                panel.repaint();
            }

            @Override public void keyReleased(KeyEvent e) { }
        });
    }


    public JPanel getView() {
        return panel;
    }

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

    public void ActionSelect() {
        setActionMode(ActionMode.SELECT);

        if (input.size()>2) {
            JGeometry shp = SDOFactory.pointsTojGeometry(input, newType);
            //TODO:Invoke select
            cancelMarked();
            //setModel(from new result);
        }
    }

    public void ActionNew() {
        setActionMode(ActionMode.NEW);

        if (input.size()>0) {
            try {
                JGeometry shp = SDOFactory.pointsTojGeometry(input, SDOFactory.sdoShape.POLYGON);

                //TODO: interface, invoke insert query
                ObjectEntity tmp = new ObjectEntity(shp);
                shapes.add(tmp);
                setMarked(shapes.indexOf(tmp));

                getMarked().saveToDb(ObjectEntity.dbc);

            } catch (SQLException e) {

            } catch (Exception e) {

            }
        }
    }

    public void ActionDelete() {
        //run query to delete
        //Delete selection
        if (getMarked()!=null) {
            //TODO: interface - invoke Delete query
            try {
                shapes.get(marked).deleteInDb(ObjectEntity.dbc);//.deteInDb();
                shapes.remove(marked);
                cancelMarked();
            } catch (Exception e) {

            }
        }
    }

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
    }


    public void ActionEditBegin() {
        if (mode==ActionMode.EDIT_BEGIN) {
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
    }

    public void ActionEdit() {
        if (editTarget!=null) {
            ObjectEntity tmp = assembleShape(shapes, editType);
            editTarget.setShape(tmp.getShape());
            panel.shapes.remove(shapes);
            shapes = temp;

            shapes.set(shapes.indexOf(editTarget), tmp);

            try {
                editTarget.saveToDb(ObjectEntity.dbc);
            } catch (SQLException e) {

            }

            editTarget = null;
            //TODO: interface - update query
        }
    }

    public void ActionAbort() {
        input.clear();

        if (mode == ActionMode.EDIT || mode==ActionMode.EDIT_MOVE) {
            panel.shapes.remove(shapes);
            shapes=temp;
        }

        cancelMarked();
        setActionMode(ActionMode.VIEW);
        //TODO reset shapes from last frame - query for present state of DB
    }

    public void ActionCommit() {
        input.clear();
        //Do something
        try {
            for (ObjectEntity e : shapes) {
                e.saveToDb(ObjectEntity.dbc);
            }
        } catch (SQLException e) {

        }
        //TODO: invoke list of queries that were prepared
        cancelMarked();
        setActionMode(ActionMode.VIEW);
    }

    public void FireAction() {
        boolean success = true;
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
        if (success) {
            setActionMode(ActionMode.VIEW);
            cancelMarked();
            input.clear();
            drawInput();
        }
    }

    public void setActionMode(ActionMode mode) {
        if (this.mode==ActionMode.EDIT_MOVE || this.mode==ActionMode.EDIT) {
            if (mode==ActionMode.EDIT_BEGIN) {
                return;
            } else if (mode==ActionMode.VIEW || mode==ActionMode.EDIT_MOVE || mode==ActionMode.EDIT) {
                this.mode=mode;
            }
        }
        this.mode = mode;
    }

    public void setMarked(int marked) {
        this.marked = marked;
        panel.control.clear();
        if (marked>-1) {
            panel.control.add(shapes.get(marked).getShape());
        }
    }

    public ObjectEntity getMarked() {
        if (marked < 0) {
        //    throw ArrayIndexOutOfBoundsException
            return null;
        }
        return shapes.get(marked);
    }

    public void cancelMarked() {
        panel.control.clear();
        this.marked = -1;
    }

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

    public void setNewType(SDOFactory.sdoShape type) {
        newType = type;
    }

    //For testing purposes
    public List<ObjectEntity> loadShapesFromFile(String str) throws IOException {

        List shapes = new ArrayList<ObjectEntity>();

        FileReader input = new FileReader(getClass().getClassLoader().getResource(str).getFile());
        BufferedReader br = new BufferedReader(input);

        String line = br.readLine();

        while (line != null) {
            Scanner in = new Scanner(line).useDelimiter(",\\s+").useLocale(Locale.ENGLISH);

            List pts = new ArrayList<Point2D>();
            int type = in.nextInt();
            while (in.hasNextFloat()) {
                double x = in.nextDouble();
                double y = in.nextDouble();
                pts.add(new Point2D.Double(x, y));
            }
            SDOFactory.sdoShape stype;
            switch(type){
                default:
                case 0:
                    stype= SDOFactory.sdoShape.POLYGON;
                    break;
                case 1:
                    stype= SDOFactory.sdoShape.LINES;
                    break;
            }
            shapes.add(new ObjectEntity(SDOFactory.pointsTojGeometry(pts, stype)));
            line = br.readLine();
        }
        br.close();

        return shapes;
    }


}
