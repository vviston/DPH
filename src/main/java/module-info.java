module com.ronko.dph {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.xml;
    requires java.logging;

    requires org.controlsfx.controls;
    requires org.kordamp.ikonli.javafx;

    opens com.ronko.dph to javafx.fxml;
    opens com.ronko.dph.controller to javafx.fxml;
    exports com.ronko.dph;
    exports com.ronko.dph.model;
    exports com.ronko.dph.controller;
    exports com.ronko.dph.service;
}