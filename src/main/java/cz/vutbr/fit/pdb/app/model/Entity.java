package cz.vutbr.fit.pdb.app.model;

import cz.vutbr.fit.pdb.app.App;
import cz.vutbr.fit.pdb.app.controller.AppController;

import java.sql.*;
import java.util.List;

/**
 * @author Imrich
 *
 * Top level abstract class to hold database table rows and provide methods to synchronize the content
 * also provides some convinience constants and all basic getters and setters. Idea to create this hierarchy comes from
 * fact that mostly interface to tables are same, and special case are extensions to some basic type rather than complete
 * reimplementations.
 */
public abstract class Entity {

    protected static final String ERR_INSERT = "Saving failed, no rows affected.";
    protected static final String ERR_SAVE ="Saving failed, no ID obtained.";

    protected static Connection conn;

    int id=-1;
    boolean created=true; //on create until first update keep this true
    boolean dirty=true; //any setX function should change this to true and later invoke update
    boolean deleted=false; //similarly on delete this must be set true

    protected static final String TABLE_NAME = "entity"; //take as example
    protected static final String ID_FIELD = "id_entity";

    public int getId() {
        return id;
    }

    protected void setId(int id) {
        setDirty(true);
        this.id = id;
    }

    protected void setNew(boolean wasCreated) {
        this.created = wasCreated;
    }

    public boolean isNew() {
        return created;
    }

    protected void setDirty(boolean wasChanged) {
        this.dirty = wasChanged;
    }

    public boolean isDirty() {
        return this.dirty;
    }

    public void setDeleted(boolean wasDeleted) {
        this.deleted = wasDeleted;
    }

    public boolean isDeleted() {
        return this.deleted;
    }

    static final String SQL_EXIST = "select distinct t."+ID_FIELD+" from "+TABLE_NAME+" t where t."+ID_FIELD+"= ?";

    /**
     * Check whether Entity is already in DB
     * @param
     * @return
     * @throws SQLException
     * @throws
     */
    public boolean Exists() throws NotFoundException {
        return idExists(this.id);
    }

    public abstract boolean idExists(int id) throws NotFoundException;

    public static void setConnection(Connection conn) {
        Entity.conn = conn;
    }

    // Returns manipulators on low level
    public abstract int insert();
    public abstract int update();
    public abstract void delete();
    public abstract List select();
    //public abstract Entity select(int id);

    public class NotFoundException extends Exception {
    }

    public static Timestamp now() {
        //return new Timestamp(System.currentTimeMillis());
        return AppController.getNow();
    }

    public static Timestamp future() {
        //return Timestamp.valueOf(String.format("9999-12-31 23:59:59"));
        return AppController.getFuture();
    }
}
