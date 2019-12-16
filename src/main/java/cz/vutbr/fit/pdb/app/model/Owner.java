package cz.vutbr.fit.pdb.app.model;

import javafx.scene.control.cell.TextFieldListCell;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedList;
import java.util.List;

/**
 * @author Imrich Štoffa
 * Class representing Owner record in database
 */
public class Owner extends Entity {

    protected static final String TABLE_NAME = "owners";
    protected static final String ID_FIELD = "owner_id";

    private String firstname;
    private String surname;
    private String address;

    public Owner(String firstname, String surname, String address) {
        this.id = -1;
        this.firstname = firstname;
        this.surname = surname;
        this.address = address;
    }

    public Owner(int owner_id, String firstname, String surname, String address) {
        this.id = owner_id;
        this.firstname = firstname;
        this.surname = surname;
        this.address = address;
        this.setDirty(false);
        this.setNew(false);
    }

    public String getFirstname() {
        setDirty(true);
        return firstname;
    }

    public void setFirstname(String firstname) {
        setDirty(true);
        this.firstname = firstname;
    }

    public String getSurname() {
        return surname;
    }

    public void setSurname(String surname) {
        setDirty(true);
        this.surname = surname;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        setDirty(true);
        this.address = address;
    }

    static final String SQL_EXIST = "select distinct t."+ID_FIELD+" from "+TABLE_NAME+" t where t."+ID_FIELD+"= ?";
    @Override
    public boolean idExists(int id) throws NotFoundException {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_EXIST);
            ps.setInt(1, id);

            if (ps.executeQuery().next()) {
                return true;
            } else return false;
        } catch (SQLException e) {
            System.err.println("Exist query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        throw new NotFoundException();
    }

    static final String SQL_INSERT = "INSERT INTO owners (firstname, surname, address) VALUES (?,?,?)";
    @Override
    public int insert() {
        final String[] genKeyCols = new String[]{"owner_id"};
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_INSERT, genKeyCols);
            ps.setString(1, firstname);
            ps.setString(2, surname);
            ps.setString(3, address);
            ps.executeUpdate();
            setDirty(false);
            setNew(false);
            ResultSet generatedKeys = ps.getGeneratedKeys();
            if (generatedKeys.next()) {
                this.setId(generatedKeys.getInt(1));
                return getId();
            }
        } catch (SQLException e) {
            System.err.println("Insert query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return -1;
    }

    static final String SQL_UPDATE = "UPDATE owners SET firstname=?, surname=?, address=? WHERE owner_id=?";
    @Override
    public int update() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_UPDATE);
            ps.setString(1, firstname);
            ps.setString(2, surname);
            ps.setString(3, address);
            ps.setInt(4, id);
            ps.executeUpdate();

            setDirty(false);
            return getId();
        } catch (SQLException e) {
            System.err.println("Update query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return this.id;
    }

    static final String SQL_DELETE = "DELETE FROM owners WHERE owner_id=?";
    @Override
    public void delete() {
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Delete query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
    }

    static final String SQL_SELECT = "SELECT o.firstname, o.surname, o.address, o.owner_id FROM owners o";
    @Override
    public List<Owner> select() {
        List<Owner> lst = new LinkedList<Owner>();
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Owner obj = new Owner(rs.getInt(4), rs.getString(1), rs.getString(2), rs.getString(3));
                //obj.setDirty(false);
                lst.add(obj);
            }
        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return lst;
    }

    static final String SQL_SELECT_BY_OWNER_ID = "SELECT o.firstname, o.surname, o.address, o.owner_id FROM owners o WHERE o.owner_id = ?";

    public Owner selectByOwnerId() {
        Owner owner = null;
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_OWNER_ID);
            ps.setInt(1, this.id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                owner = new Owner(rs.getInt(4), rs.getString(1), rs.getString(2), rs.getString(3));

            }
        } catch (SQLException e) {
            System.err.println("Select * query failed" + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected happened" + e.getMessage());
        }
        return owner;
    }

}
