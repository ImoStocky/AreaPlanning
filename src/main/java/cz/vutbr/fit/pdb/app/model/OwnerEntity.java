package cz.vutbr.fit.pdb.app.model;

public class OwnerEntity extends Entity {
    private int owner_id;
    private String firstname;
    private String surename;
    private String address;

    public OwnerEntity(int owner_id, String firstname, String surename, String address) {
        this.owner_id = owner_id;
        this.firstname = firstname;
        this.surename = surename;
        this.address = address;
    }

    public int getOwner_id() {
        return owner_id;
    }

    public void setOwner_id(int owner_id) {
        this.owner_id = owner_id;
    }

    public String getFirstname() {
        return firstname;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }

    public String getSurename() {
        return surename;
    }

    public void setSurename(String surename) {
        this.surename = surename;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
