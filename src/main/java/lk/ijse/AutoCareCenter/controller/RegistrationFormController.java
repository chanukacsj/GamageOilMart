package lk.ijse.AutoCareCenter.controller;



import com.jfoenix.controls.JFXPasswordField;
import com.jfoenix.controls.JFXTextField;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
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
import java.sql.SQLException;

public class RegistrationFormController {

    @FXML
    private JFXPasswordField txtPw;

    @FXML
    private JFXTextField txtUserName;

    public AnchorPane rootNode;

    @FXML
    void btnRegisterOnAction(ActionEvent event) {
        if (isValid()) {
            String user_id = txtUserName.getText();
            String pw = txtPw.getText();
            System.out.println("" + user_id + " " + pw);
            saveUser(user_id, pw);
        }
    }

    private void saveUser(String user_Name, String pw) {
        try {
            Connection connection = DbConnection.getInstance().getConnection();

            String checkSql = "SELECT username FROM users WHERE username = ?";
            PreparedStatement checkPstm = connection.prepareStatement(checkSql);
            checkPstm.setString(1, user_Name);
            if (checkPstm.executeQuery().next()) {
                new Alert(Alert.AlertType.WARNING, "Username already exists!").show();
                return;
            }

            String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
            PreparedStatement pstm = connection.prepareStatement(sql);
            pstm.setString(1, user_Name);
            pstm.setString(2, pw);

            if (pstm.executeUpdate() > 0) {
                new Alert(Alert.AlertType.CONFIRMATION, "User registered successfully!").show();
                navigateToTheDashboard();
            }

        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Error saving user: " + e.getMessage()).show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    @FXML
    private void navigateToTheDashboard() throws IOException {
        AnchorPane rootNode = FXMLLoader.load(this.getClass().getResource("/view/dashboard_form.fxml"));

        Scene scene = new Scene(rootNode);

        Stage stage = (Stage)this.rootNode.getScene().getWindow();
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.setTitle("Dashboard Form");
    }

    public void LinkOnBackButton(ActionEvent actionEvent) throws IOException {
        AnchorPane rootNode = FXMLLoader.load(this.getClass().getResource("/view/login_form.fxml"));

        Scene scene = new Scene(rootNode);

        Stage stage = (Stage)this.rootNode.getScene().getWindow();
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.setTitle("Login Form");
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
