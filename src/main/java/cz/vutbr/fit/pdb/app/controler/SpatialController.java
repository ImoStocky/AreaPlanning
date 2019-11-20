package cz.vutbr.fit.pdb.app.controler;

import cz.vutbr.fit.pdb.app.model.SDOFactory;
import cz.vutbr.fit.pdb.app.view.SpatialView;
import oracle.spatial.geometry.JGeometry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class SpatialController {

    SpatialView panel;

    List<JGeometry> shapes; //This is actual state, when model is set, list is reset
    List<List<JGeometry>> model;

    final List<Point2D> input;
    int marked;

    public SDOFactory.shapes newType;
    //To define action transitions - behaviour will be described by some kind of graph ?j
    enum ActionMode {
        VIEW, SELECT, EDIT, NEW, DELETE, MOVE
    }

    ActionMode mode = ActionMode.VIEW;



    public SpatialController() {
        panel = new SpatialView(500,500);
        input = new LinkedList<Point2D>();

        initListeners();

        setModel(new ArrayList<JGeometry>());
        cancelMarked();
    }

    public int selectShape(Point2D click, List<JGeometry> shapes) {
        int idx = -1; //Not found or none
        ArrayList input = new ArrayList();
        input.add(click);
        JGeometry pt = SDOFactory.pointsTojGeometry(input, SDOFactory.shapes.POINT);
        for (JGeometry obj : shapes) {
            idx += 1;
            try {
                if (pt.isInside(obj, 1, "False")) {
                    setMarked(idx);
                    return idx;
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
        Point2D[] pts = shape.getJavaPoints();
        List tmp = new ArrayList<Point2D>();
        for (Point2D pt:pts) {
            tmp.clear();
            tmp.add(pt);
            editLayer.add(SDOFactory.pointsTojGeometry(tmp, SDOFactory.shapes.POINT));
        }
        return editLayer;
    }

    private JGeometry assembelShape(List<JGeometry> shapes) {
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
                        //e.consume();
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
                }
            }
        );

        panel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                //super.mouseDragged(e);
                //Point2D dPoint = new Point.Double(e.getX(), e.getY());
                if (mode==ActionMode.VIEW) {
                    mode = ActionMode.MOVE;
                    input.add(e.getPoint());
                    if (input.size() > 1) {
                        //Do not consume input
                        ActionMove();
                    }
                }
                panel.repaint();
            }
        });

        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                super.componentResized(e);
            }
        });

        panel.addKeyListener(new KeyListener() {
            @Override
            public void keyTyped(KeyEvent e) {

            }

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.isControlDown()){
                    //While selecting use right buffer
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
            }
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
        JGeometry shp = SDOFactory.pointsTojGeometry(input, newType);
    }

    public void ActionNew() { //TODO: handle reflection back to model if should be
        JGeometry shp = SDOFactory.pointsTojGeometry(input, newType);
        shapes.add(shp);
        input.clear();
    }

    public void ActionDelete() {
        //run query to delete
        //Delete selection
        shapes.remove(marked);
    }

    public void ActionMove() {
        JGeometry shape = getMarked();
        if (shape!=null) {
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

    public void ActonEdit() {

    }
    public void ActionAbort() {

    }
    public void ActionCommit() {
        //Merge layers update the model in DB
    }

    public void FireAction() {
        switch (mode){
            case SELECT: {

            }
            case NEW: {

            }
            case EDIT: {

            }
            case DELETE: {

            }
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
        if (input.size()>1) {
            panel.control.clear();
            panel.control.add(SDOFactory.pointsTojGeometry(input, SDOFactory.shapes.POLYGON));
        }
    }
}
