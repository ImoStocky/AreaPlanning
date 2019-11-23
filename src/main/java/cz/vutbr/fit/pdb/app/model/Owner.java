package cz.vutbr.fit.pdb.app.model;

import javafx.scene.control.cell.TextFieldListCell;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.List;

public class Owner extends Entity {

    protected static final String TABLE_NAME = "owners"; //take as example
    protected static final String ID_FIELD = "owner_id";

    private String firstname;
    private String surname;
    private String address;

    public Owner(String firstname, String surname, String address) {
        this.id = -1;
        this.firstname = firstname;
        this.surname = surname;
        this.address = address;
        this.setDirty(true);
    }

    private Owner(int owner_id, String firstname, String surname, String address) {
        this.id = owner_id;
        this.firstname = firstname;
        this.surname = surname;
        this.address = address;
        this.setDirty(false);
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

    @Override
    public int insert() {
        final String SQL_INSERT = "INSERT INTO owners (firstname, surname, address) VALUES (?,?,?)";
        final String[] genKeyCols = new String[]{"owner_id"};
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_INSERT, genKeyCols);
            ps.setString(1, firstname);
            ps.setString(2, surname);
            ps.setString(3, address);
            ps.executeUpdate();

            ResultSet generatedKeys = ps.getGeneratedKeys();
            if (generatedKeys.next()) {
                this.setId(generatedKeys.getInt(1));
            } else {
                throw new SQLException("Saving of image failed, no ID obtained.");
            }
        } catch (SQLException e) {

        }
        return this.id;
    }
    @Override
    public int update() {
        final String SQL_UPDATE = "UPDATE owners SET firstname=?, surname=?, address=? WHERE owner_id=?";
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_UPDATE);
            ps.setString(1, firstname);
            ps.setString(2, surname);
            ps.setString(3, address);
            ps.setInt(4, id);
            ps.executeUpdate();
        } catch (SQLException e) {

        }
        return this.id;
    }
    @Override
    public void delete() {
        final String SQL_DELETE = "DELETE FROM owners WHERE owner_id=?";
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_DELETE);
            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {

        }
    }
    @Override
    public List<Owner> select() throws NotFoundException {
        final String SQL_SELECT = "SELECT o.firstname, o.surname, o.address, o.owner_id FROM owners o";
        List<Owner> lst = new LinkedList<Owner>();
        try {
            PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
            ResultSet rs = ps.executeQuery();

            if (!rs.first()) {
                throw new NotFoundException();
            }
            while (rs.next()) {
                Owner obj = new Owner(rs.getInt(4), rs.getString(1), rs.getString(2), rs.getString(3));
                //obj.setDirty(false);
                lst.add(obj);
            }
        } catch (SQLException e) {
        }
        return lst;
    }
}
