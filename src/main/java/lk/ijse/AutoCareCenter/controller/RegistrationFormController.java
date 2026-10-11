package lk.ijse.AutoCareCenter.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import lk.ijse.AutoCareCenter.Util.Regex;
import lk.ijse.AutoCareCenter.db.DbConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class RegistrationFormController {

    @FXML
    private PasswordField txtPw;

    @FXML
    private TextField txtUserName;

    public AnchorPane rootNode;

    @FXML
    void btnRegisterOnAction(ActionEvent event) {
        if (isValid()) {
            String userName = txtUserName.getText().trim();
            String pw = txtPw.getText();
            saveUser(userName, pw);
        }
    }

    private void saveUser(String userName, String pw) {
        String checkSql = "SELECT username FROM users WHERE username = ?";
        String insertSql = "INSERT INTO users (username, password) VALUES (?, ?)";

        try {
            Connection connection = DbConnection.getInstance().getConnection();

            try (PreparedStatement checkPstm = connection.prepareStatement(checkSql)) {
                checkPstm.setString(1, userName);
                try (ResultSet rs = checkPstm.executeQuery()) {
                    if (rs.next()) {
                        new Alert(Alert.AlertType.WARNING, "Username already exists!").show();
                        return;
                    }
                }
            }

            String hashedPassword = BCrypt.hashpw(pw, BCrypt.gensalt());

            try (PreparedStatement pstm = connection.prepareStatement(insertSql)) {
                pstm.setString(1, userName);
                pstm.setString(2, hashedPassword);

                if (pstm.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "User registered successfully!").show();
                    navigateToTheDashboard();
                }
            }

        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Error saving user: " + e.getMessage()).show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @FXML
    private void navigateToTheDashboard() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/dashboard_form.fxml")
        );

        Parent dashboardRoot = loader.load();

        Stage stage = (Stage) rootNode.getScene().getWindow();

        // Keep SAME Scene
        Scene currentScene = stage.getScene();
        currentScene.setRoot(dashboardRoot);

        stage.setTitle("Gamage Oil Mart - Dashboard");
        stage.setResizable(true);
        stage.setMaximized(true);
    }


    @FXML
    public void LinkOnBackButton(ActionEvent actionEvent) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/login_form.fxml")
        );

        Parent loginRoot = loader.load();

        Stage stage = (Stage) rootNode.getScene().getWindow();

        // Keep SAME Scene
        Scene currentScene = stage.getScene();
        currentScene.setRoot(loginRoot);

        stage.setTitle("Gamage Oil Mart");
        stage.setResizable(true);
        stage.setMaximized(true);
    }
    public boolean isValid() {
        if (txtUserName.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Username cannot be empty!").show();
            txtUserName.requestFocus();
            return false;
        }

        if (txtPw.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Password cannot be empty!").show();
            txtPw.requestFocus();
            return false;
        }

        return true;
    }

    public void userNameKey(KeyEvent keyEvent) {
        Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.USERNAME, txtUserName);
    }

    public void passwordKey(KeyEvent keyEvent) {
        Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.PASSWORD, txtPw);
    }
}
