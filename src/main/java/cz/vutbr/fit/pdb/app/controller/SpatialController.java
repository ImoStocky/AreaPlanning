package cz.vutbr.fit.pdb.app.controller;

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
import java.lang.reflect.Array;
import java.util.*;
import java.util.List;

public class SpatialController {

    SpatialView panel;

    List<JGeometry> shapes; //This is model
    int selected = -1;
    List<Integer> leftSel;
    List<Integer> rightSel;

    Point clickPos;

    public SpatialController() {
        panel = new SpatialView(500,500);

        leftSel = new LinkedList<Integer>();
        rightSel = new LinkedList<Integer>();

        setModel(new ArrayList<JGeometry>());

        initListeners();
    }

    private void initListeners() {
        panel.addMouseListener(
                new MouseAdapter() {

                    @Override
                    public void mousePressed(MouseEvent e) {
                        clickPos=e.getPoint();
                        if (e.getClickCount() == 2 && !e.isConsumed()) {
                            e.consume();
                            //System.out.println("Double Click");

                            if(!leftSel.isEmpty()){
                                //toggleEdit(leftSel);
                            }
                        }

                        int x = -1;
                        if ((x = selectShape(e.getPoint())) > -1) {
                            leftSel.clear();
                            leftSel.add(x);
                        }
                        setSelected(x);
                        panel.repaint();
                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {
                        //System.out.println("Release");
                    }
                }
        );

        panel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                Point dPoint;
                dPoint=new Point(clickPos);
                //point.setLocation(me.getLocationOnScreen().x - mapCanvas.getX(),
                //        me.getLocationOnScreen().x - mapCanvas.getY());

                clickPos.setLocation(e.getPoint());
                dPoint.setLocation(clickPos.x - dPoint.x, clickPos.y - dPoint.y);
                if (selected > -1) {
                    JGeometry tmp = translate(shapes.get(selected), dPoint.x, dPoint.y);
                    shapes.set(selected, tmp);
                    panel.updateUI();
                    //System.out.printf("%d, %d\n",dPoint.x,dPoint.y);
                }
                //System.out.println("Drag");
            }
        });

        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                super.componentResized(e);
            }
        });
    }

    public int selectShape(Point click) {
        int idx = -1; //Not found or none
        ArrayList input = new ArrayList();
        input.add(click);
        JGeometry pt = SDOFactory.pointsTojGeometry(input, SDOFactory.shapes.POINT);
        for (JGeometry obj : shapes) {
            idx += 1;
            try {
                if (pt.isInside(obj, 1, "False")) {
                    return idx;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return -1;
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
            //System.out.println("region failed xform " + eq.getMessage());
        }
        return region; //dunno what to return
    }

    private void setModel(List<JGeometry>model) {
        shapes = model;
        panel.shapes = shapes;
    }
    private void setSelected(int idx) { if (idx >= -1 && idx < shapes.size()) selected = idx; panel.selected = selected; }
    private int getSelected() { return selected; }
}