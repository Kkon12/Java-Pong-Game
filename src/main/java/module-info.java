module hr.algebra.pong {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.jfr;
   requires org.slf4j;
    requires java.desktop;
    requires java.rmi;
    requires java.naming;






    opens hr.algebra.pong to javafx.fxml;
    exports hr.algebra.pong;
    opens hr.algebra.pong.controller to javafx.fxml;
    exports hr.algebra.pong.controller;
    exports hr.algebra.pong.rmi;

}