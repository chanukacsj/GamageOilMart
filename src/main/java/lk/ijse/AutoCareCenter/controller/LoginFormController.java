package lk.ijse.AutoCareCenter.controller;

import com.jfoenix.controls.JFXTextField;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import lk.ijse.AutoCareCenter.Util.Regex;
import lk.ijse.AutoCareCenter.db.DbConnection;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginFormController {
    public TextField txtUserId;
    public TextField txtPassword;


    public void btnLoginOnAction(ActionEvent actionEvent) throws IOException {
        if (isValid()) {
            String userName = txtUserId.getText();
            String pw = txtPassword.getText();

            try {
                checkCredential(userName, pw);
            } catch (SQLException e) {
                new Alert(Alert.AlertType.ERROR, "OOPS! something went wrong").show();
            }
        }
    }

    private void checkCredential(String userName, String pw) throws SQLException, IOException {
        String sql = "SELECT username, password FROM users WHERE username = ?";

        Connection connection = DbConnection.getInstance().getConnection();
        PreparedStatement pstm = connection.prepareStatement(sql);
        pstm.setString(1, userName);

        ResultSet resultSet = pstm.executeQuery();
        if (resultSet.next()) {
            String dbPw = resultSet.getString("password");

            if (dbPw.equals(pw)) {
                navigateToTheDashboard();
            } else {
                new Alert(Alert.AlertType.ERROR, "Password is incorrect!").show();
            }
        } else {
            new Alert(Alert.AlertType.INFORMATION, "User not found!").show();
        }
    }


    @FXML
    private void navigateToTheDashboard() throws IOException {

        Parent root = FXMLLoader.load(
                getClass().getResource("/view/dashboard_form.fxml")
        );

        Stage stage = (Stage) txtUserId.getScene().getWindow();

        stage.setScene(new Scene(root));
        stage.centerOnScreen();
        stage.setTitle("Dashboard");
    }

    public void linkRegistrationOnAction(ActionEvent actionEvent) throws IOException {

        Parent root = FXMLLoader.load(
                getClass().getResource("/view/registration_form.fxml")
        );

        Stage stage = (Stage) txtUserId.getScene().getWindow();

        stage.setScene(new Scene(root));
        stage.centerOnScreen();
        stage.setTitle("Registration Form");
    }

    public boolean isValid() {

        if (txtUserId.getText().trim().isEmpty()) {
            showWarn("Enter username");
            txtUserId.requestFocus();
            return false;
        }

        if (txtPassword.getText().trim().isEmpty()) {
            showWarn("Enter password");
            txtPassword.requestFocus();
            return false;
        }

        if (txtUserId.getText().length() < 3) {
            showWarn("Username too short");
            return false;
        }

        if (txtPassword.getText().length() < 4) {
            showWarn("Password too short");
            return false;
        }

        return true;
    }

    private void showWarn(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).show();
    }
}
