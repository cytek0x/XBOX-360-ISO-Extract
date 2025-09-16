module cytek.xbox360isoextract {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens cytek.xbox360isoextract to javafx.fxml;
    exports cytek.xbox360isoextract;
}