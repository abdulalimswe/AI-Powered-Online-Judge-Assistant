module com.aipoj.client {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires java.net.http;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires static lombok;

    opens com.aipoj.client            to javafx.fxml;
    opens com.aipoj.client.controller to javafx.fxml;
    opens com.aipoj.client.model      to com.fasterxml.jackson.databind;

    exports com.aipoj.client;
    exports com.aipoj.client.controller;
    exports com.aipoj.client.service;
    exports com.aipoj.client.model;
}

