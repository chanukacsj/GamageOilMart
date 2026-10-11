package lk.ijse.AutoCareCenter.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import lk.ijse.AutoCareCenter.db.DbConnection;
import org.mindrot.jbcrypt.BCrypt;
import lk.ijse.AutoCareCenter.Util.UserSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginFormController {
//    public TextField txtUserId;
//    public TextField txtPassword;
    @FXML
    private TextField txtUserId;

    @FXML
    private PasswordField txtPassword;

    public void btnLoginOnAction(ActionEvent actionEvent) throws IOException {
        if (isValid()) {
            String userName = txtUserId.getText().trim();
            String pw = txtPassword.getText();

            try {
                checkCredential(userName, pw);
            } catch (SQLException e) {
                new Alert(Alert.AlertType.ERROR, "OOPS! Something went wrong connecting to database.").show();
            }
        }
    }

    private void checkCredential(String userName, String pw) throws SQLException, IOException {

        String sql = "SELECT username, password, role FROM users WHERE username = ?";

        Connection connection = DbConnection.getInstance().getConnection();

        try (PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setString(1, userName);

            try (ResultSet resultSet = pstm.executeQuery()) {

                if (resultSet.next()) {

                    String dbPw = resultSet.getString("password");
                    String role = resultSet.getString("role");

                    boolean passwordMatches = false;

                    // BCrypt password
                    if (dbPw.startsWith("$2a$")
                            || dbPw.startsWith("$2b$")
                            || dbPw.startsWith("$2y$")) {

                        passwordMatches = BCrypt.checkpw(pw, dbPw);

                    }
                    // Old plain text password
                    else if (dbPw.equals(pw)) {

                        passwordMatches = true;

                        // Convert old password to BCrypt
                        upgradePasswordHash(userName, pw);
                    }

                    if (passwordMatches) {

                        // SAVE LOGGED-IN USER + ROLE
                        UserSession.setUser(userName, role);

                        System.out.println("Logged User : " + userName);
                        System.out.println("User Role   : " + role);

                        navigateToTheDashboard();

                    } else {

                        new Alert(
                                Alert.AlertType.ERROR,
                                "Password is incorrect!"
                        ).show();
                    }

                } else {

                    new Alert(
                            Alert.AlertType.INFORMATION,
                            "User not found!"
                    ).show();
                }
            }
        }
    }

    private void upgradePasswordHash(String userName, String plainPassword) {
        String updateSql = "UPDATE users SET password = ? WHERE username = ?";
        try {
            Connection connection = DbConnection.getInstance().getConnection();
            try (PreparedStatement pstm = connection.prepareStatement(updateSql)) {
                pstm.setString(1, BCrypt.hashpw(plainPassword, BCrypt.gensalt()));
                pstm.setString(2, userName);
                pstm.executeUpdate();
            }
        } catch (Exception e) {
            // Non-blocking password hash upgrade
        }
    }

    @FXML
    private void navigateToTheDashboard() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/dashboard_form.fxml")
        );

        Parent dashboardRoot = loader.load();

        Stage stage = (Stage) txtUserId.getScene().getWindow();

        // Keep SAME Scene
        Scene currentScene = stage.getScene();
        currentScene.setRoot(dashboardRoot);

        stage.setTitle("Gamage Oil Mart - Dashboard");
        stage.setResizable(true);
        stage.setMaximized(true);
    }
    @FXML
    public void linkRegistrationOnAction(ActionEvent actionEvent) throws IOException {

//        FXMLLoader loader = new FXMLLoader(
//                getClass().getResource("/view/registration_form.fxml")
//        );
//
//        Parent registrationRoot = loader.load();
//
//        Stage stage = (Stage) txtUserId.getScene().getWindow();
//
//        // Keep the SAME Scene and SAME Stage
//        Scene currentScene = stage.getScene();
//        currentScene.setRoot(registrationRoot);
//
//        stage.setTitle("Gamage Oil Mart - Registration");
//
//        // Keep window maximized
//        stage.setMaximized(true);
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

        if (txtUserId.getText().trim().length() < 3) {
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
