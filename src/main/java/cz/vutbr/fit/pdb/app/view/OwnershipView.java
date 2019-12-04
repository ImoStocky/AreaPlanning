package cz.vutbr.fit.pdb.app.view;

import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

public class OwnershipView {

    private static class OwnerListItem {
        private String name;
        private String address;
        private String fromDate;
        private String toDate;


        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getFromDate() {
            return fromDate;
        }

        public void setFromDate(String fromDate) {
            this.fromDate = fromDate;
        }

        public String getToDate() {
            return toDate;
        }

        public void setToDate(String toDate) {
            this.toDate = toDate;
        }

        public OwnerListItem(String name, String address, String fromDate, String toDate) {

            this.name = name;
            this.address = address;
            this.fromDate  = fromDate;
            this.toDate = toDate;
        }
    }

    private class OwnerListCell extends ListCell<OwnerListItem> {
        private VBox content;
        private Text name;
        private Text address;
        private Text date;

        public OwnerListCell() {
            super();
            name = new Text();
            address = new Text();
            date = new Text();
            content = new VBox(name, address, date);
            content.setSpacing(10);
        }

        @Override
        protected void updateItem(OwnerListItem item, boolean empty) {
            super.updateItem(item, empty);
            if (item != null && !empty) { // <== test for null item and empty parameter
                name.setText(item.getName());
                address.setText(item.getAddress());
                date.setText(item.getFromDate() + " - " + item.getToDate());
                setGraphic(content);
            } else {
                setGraphic(null);
            }
        }
    }
}
