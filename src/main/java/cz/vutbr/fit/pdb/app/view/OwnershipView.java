package cz.vutbr.fit.pdb.app.view;

import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;

/**
 * @author Silvester Lipjanec
 * Keep classes related to list view on ownership tab
 */
public class OwnershipView {

    /**
     * Class folds together data related to owners and ownerships into one class.
     * Keep only data which needs to be shown in ownership list on ownership tab
     */
    public static class OwnerListItem {
        private int number;
        private String firstName;
        private String sureName;
        private String address;
        private Timestamp fromDate;
        private Timestamp toDate;
        private int ownership_id;
        private int owner_id;


        public void setNumber(int number) {
            this.number = number;
        }

        public String getFirstName() {
            return firstName;
        }

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public String getSureName() {
            return sureName;
        }

        public void setSureName(String sureName) {
            this.sureName = sureName;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public Timestamp getFromDate() {
            return fromDate;
        }

        public void setFromDate(Timestamp fromDate) {
            this.fromDate = fromDate;
        }

        public Timestamp getToDate() {
            return toDate;
        }

        public void setToDate(Timestamp toDate) {
            this.toDate = toDate;
        }

        public int getOwnership_id() {
            return ownership_id;
        }

        public void setOwnership_id(int ownership_id) {
            this.ownership_id = ownership_id;
        }

        public int getOwner_id() {
            return owner_id;
        }

        public void setOwner_id(int owner_id) {
            this.owner_id = owner_id;
        }

        public int getNumber() {
            return number;
        }

        public OwnerListItem(int number, String firstName, String sureName, String address, Timestamp fromDate, Timestamp toDate, int ownership_id, int owner_id) {
            this.number = number;
            this.firstName = firstName;
            this.sureName = sureName;
            this.address = address;
            this.fromDate  = fromDate;
            this.toDate = toDate;
            this.ownership_id = ownership_id;
            this.owner_id = owner_id;
        }
    }

    /**
     * Represent list cell which is based on data from OwnerListItem class
     */
    public static class OwnerListCell extends ListCell<OwnerListItem> {

        private HBox content;
        private Text number;
        private Text name;
        private Text address;
        private Text date;

        public OwnerListCell() {
            super();
            number = new Text();
            name = new Text();
            address = new Text();
            date = new Text();
            VBox dataContent = new VBox(name, address, date);
            content = new HBox(number, dataContent);

            content.setSpacing(10);
        }

        /**
         * Set list cell item based on data given by parameter item
         * @param item OwnerListItem
         * @param empty
         */
        @Override
        protected void updateItem(OwnerListItem item, boolean empty) {
            String defaultName = "unknown";
            String defaultAddress = "unknown";
            String defaultFromDate = "undefined";
            String defaultToDate = "undefined";

            super.updateItem(item, empty);
            if (item != null && !empty) { // <== test for null item and empty parameter
                String name = item.getFirstName() + " " + item.getSureName();
                String address = item.getAddress() != null ? item.getAddress() : defaultAddress;
                String fromDate = item.getFromDate() != null ? new SimpleDateFormat("dd/MM/yyyy").format(item.getFromDate()) : defaultFromDate;
                String toDate = item.getToDate() != null && !item.getToDate().equals(Timestamp.valueOf(String.format("9999-12-31 23:59:59"))) ?
                        new SimpleDateFormat("dd/MM/yyyy").format(item.getToDate()) : defaultToDate;
                name = name.trim() != "" ? name : defaultName;


                this.number.setText(Integer.toString(item.getNumber()) + ".");
                this.name.setText(name);
                this.address.setText(address);
                this.date.setText(fromDate + " - " + toDate);
                setGraphic(content);
            } else {
                setGraphic(null);
            }
        }
    }
}
