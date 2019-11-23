package cz.vutbr.fit.pdb.app.model;

import java.sql.*;
import java.util.List;


public abstract class Entity {

    protected static final String ERR_INSERT = "Saving failed, no rows affected.";
    protected static final String ERR_SAVE ="Saving failed, no ID obtained.";

    protected static Connection conn;

    int id;
    boolean dirty;

    protected static final String TABLE_NAME = "entity"; //take as example
    protected static final String ID_FIELD = "id_entity";
    protected static final String SQL_EXIST = "select distinct t."+ID_FIELD+" from "+TABLE_NAME+" t where t."+ID_FIELD+"= ?";

    public int getId() {
        return id;
    }

    protected void setId(int id) {
        this.id = id;
    }

    protected void setDirty(boolean wasChanged) {
        dirty = wasChanged;
    }

    public boolean isDirty() {
        return this.dirty;
    }

    /**
     * Check whether Entity is already in DB
     * @param
     * @return
     * @throws SQLException
     * @throws
     */

    public boolean Exists() throws SQLException, NotFoundException {
        return idExists(this.id);
    }

    public boolean idExists(int id) throws SQLException, NotFoundException {

        try {
            PreparedStatement ps = conn.prepareStatement(SQL_EXIST);
            ps.setInt(1, id);

            if (ps.executeQuery().next())
                return true;
            else throw new NotFoundException();

        } catch (NotFoundException e) {
        } catch (SQLException e) {
        }
        return false;
    }

    public static class NotFoundException extends Exception {
        // nothing to extend
    }

    public void setConnection(Connection conn) {
        this.conn = conn;
    }

    // Returns manipulators on low level
    public abstract int insert();
    public abstract int update();
    public abstract void delete();
    public abstract List select() throws NotFoundException;
}
