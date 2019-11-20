package cz.vutbr.fit.pdb.app.controller;

import cz.vutbr.fit.pdb.app.model.SDOFactory;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class SpatialController {

    SpatialView panel;

    List<JGeometry> temp;
    List<JGeometry> shapes; //This is actual state, when model is set, list is reset
    List<List<JGeometry>> model;

    List<Point2D> input;
    int marked;

    JGeometry editTarget;

    public SDOFactory.shapes newType;
    //To define action transitions - behaviour will be described by some kind of graph ?j
    enum ActionMode {
        VIEW, SELECT, EDIT, EDIT_MOVE, NEW, DELETE, MOVE
    }

    ActionMode mode;

    public SpatialController() {
        panel = new SpatialView(500,500);
        input = new LinkedList<Point2D>();

        initListeners();

        setModel(new ArrayList<JGeometry>());
        cancelMarked();

        temp = new LinkedList<JGeometry>();
        editTarget = null;
        mode = ActionMode.VIEW;
        setNewType(SDOFactory.shapes.CIRCLE);
    }

    public int selectShape(Point2D click, List<JGeometry> shapes) {
        int idx = -1; //Not found or none
        int tolerance = 5;
        ArrayList input = new ArrayList();
        input.add(click);
        JGeometry pt = SDOFactory.pointsTojGeometry(input, SDOFactory.shapes.POINT);
        for (JGeometry obj : shapes) {
            idx += 1;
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
    private List<JGeometry> explodeShape(JGeometry shape) {
        //toEdit = new Pair(editing, shapes.get(editing));
        List editLayer = new LinkedList<JGeometry>();
        double[] pts = shape.getOrdinatesArray();
        List tmp = new ArrayList<Point2D>();
        for (int idx = 0; idx < pts.length-1; idx+=2) {
            tmp.clear();
            tmp.add(new Point2D.Double(pts[idx],pts[idx+1]));
            editLayer.add(SDOFactory.pointsTojGeometry(tmp, SDOFactory.shapes.POINT));
        }
        return editLayer;
    }

    private JGeometry assembleShape(List<JGeometry> shapes) {
        List tmp = new ArrayList<Point2D>();
        for (JGeometry pt:shapes) {
            tmp.add(pt.getJavaPoint());
        }

        JGeometry obj = SDOFactory.pointsTojGeometry(tmp, SDOFactory.shapes.POLYGON);
        return obj;
    }

    public void add(List pt, SDOFactory.shapes type) {
        shapes.add(SDOFactory.pointsTojGeometry(pt, type));
    }

    private void initListeners() {

        panel.addMouseListener(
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

        panel.addMouseMotionListener(new MouseAdapter() {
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

        panel.addKeyListener(new KeyListener() {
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
                        setActionMode(ActionMode.EDIT);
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

    //For testing purposes
    public List<JGeometry> loadShapesFromFile(String str) throws IOException {

        //List shapes = new ArrayList<JGeometry>();

        FileReader input = new FileReader(getClass().getClassLoader().getResource(str).getFile());
        BufferedReader br = new BufferedReader(input);

        String line = br.readLine();
        shapes.clear();

        while (line != null) {
            Scanner in = new Scanner(line).useDelimiter(",\\s+").useLocale(Locale.ENGLISH);

            List pts = new ArrayList<Point2D>();
            while (in.hasNextFloat()) {
                double x = in.nextDouble();
                double y = in.nextDouble();
                pts.add(new Point2D.Double(x, y));
            }
            shapes.add(SDOFactory.pointsTojGeometry(pts, SDOFactory.shapes.POLYGON));
            line = br.readLine();
        }
        br.close();

        return shapes;
    }

    public JPanel getView() {
        return panel;
    }

    //Placed randomly for now
    public static JGeometry translate(JGeometry region, double x, double y) {
        try {
            return region.affineTransforms(
                    true, x, y, 0,
                    false, null, 0, 0, 0,
                    false, null, null, 0, 0,
                    false, 0, 0, 0, 0, 0, 0,
                    false, null, null, 0,
                    false, null, null);
        } catch (java.lang.Exception eq) {
            System.out.println("region failed to transform" + eq.getMessage());
        }
        return region; //dunno what to return
    }

    public void setModel(List<JGeometry> shapes) {
        if (this.input!=null)
            this.input.clear();
        if (this.model!=null)
            this.model.clear();
        else {
            this.model = new LinkedList<List<JGeometry>>();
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
            //Invoke select
            cancelMarked();
            //setModel(from new result);
        }
    }

    public void ActionNew() {
        setActionMode(ActionMode.NEW);

        if (input.size()>0) {
            try {
                JGeometry shp = SDOFactory.pointsTojGeometry(input, newType);

                //TODO: interface, invoke insert query
                shapes.add(shp);
                setMarked(shapes.indexOf(shp));


            } catch (Exception e) {

            }
        }
    }

    public void ActionDelete() {
        //run query to delete
        //Delete selection
        if (getMarked()!=null) {
            //TODO: interface - invoke Delete query
            shapes.remove(marked);
            cancelMarked();
        }
    }

    public void ActionMove() {

        JGeometry shape = getMarked();
        if (shape!=null && input.size()>1) {

            JGeometry dShape = translate(shape, input.get(input.size()-1).getX()-input.get(0).getX(),
                    input.get(input.size()-1).getY()-input.get(0).getY());
            shapes.set(marked, dShape);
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

        if (getMarked()!=null) {
            editTarget = getMarked();
            cancelMarked();
            temp = shapes;
            shapes = explodeShape(editTarget);
            panel.shapes.add(shapes);
        }
    }

    public void ActionEdit() {
        if (editTarget!=null) {
            JGeometry tmp = assembleShape(shapes);
            panel.shapes.remove(shapes);
            shapes = temp;

            shapes.set(shapes.indexOf(editTarget), tmp);
            editTarget = null;
            //TODO: interface - update query
        }
    }

    public void ActionAbort() {
        input.clear();

        if (mode == ActionMode.EDIT) {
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
        this.mode = mode;
    }

    public void setMarked(int marked) {
        this.marked = marked;
        panel.control.clear();
        if (marked>-1) {
            panel.control.add(shapes.get(marked));
        }
    }

    public JGeometry getMarked() {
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
        drawInput(SDOFactory.shapes.POLYGON);
    }

    public void drawInput(SDOFactory.shapes type) {

        panel.control.clear();
        if (input.size()>1) {
            panel.control.add(SDOFactory.pointsTojGeometry(input, type));
        }
    }

    public void setNewType(SDOFactory.shapes type) {
        newType = type;
    }
}
