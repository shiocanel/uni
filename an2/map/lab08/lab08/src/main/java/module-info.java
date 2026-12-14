module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    exports app;
    exports domain.model;
    exports exception;
    exports repository;
    exports service;
    exports service.report;
    exports util.paging;
    exports utils.observer;
    exports validation;

    opens ui.controller to javafx.fxml;
}
