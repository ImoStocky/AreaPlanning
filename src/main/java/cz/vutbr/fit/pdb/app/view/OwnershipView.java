package cz.vutbr.fit.pdb.app.view;

import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

public class OwnershipView {

    public static class OwnerListItem {
        private int number;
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

        public int getNumber() {
            return number;
        }

        public OwnerListItem(int number, String name, String address, String fromDate, String toDate) {
            this.number = number;
            this.name = name;
            this.address = address;
            this.fromDate  = fromDate;
            this.toDate = toDate;
        }
    }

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

        @Override
        protected void updateItem(OwnerListItem item, boolean empty) {
            super.updateItem(item, empty);
            if (item != null && !empty) { // <== test for null item and empty parameter
                number.setText(Integer.toString(item.getNumber()) + ".");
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
