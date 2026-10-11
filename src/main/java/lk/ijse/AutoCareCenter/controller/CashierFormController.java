package lk.ijse.AutoCareCenter.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.AutoCareCenter.db.DbConnection;
import lk.ijse.AutoCareCenter.model.tm.CashierTm;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CashierFormController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private PasswordField txtConfirmPassword;

    @FXML
    private TableView<CashierTm> tblCashiers;

    @FXML
    private TableColumn<CashierTm, String> colUsername;

    @FXML
    private TableColumn<CashierTm, String> colRole;

    public void initialize() {

        colUsername.setCellValueFactory(
                new PropertyValueFactory<>("username")
        );

        colRole.setCellValueFactory(
                new PropertyValueFactory<>("role")
        );

        loadCashiers();
    }

    @FXML
    void btnAddCashierOnAction(ActionEvent event) {

        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();
        String confirmPassword = txtConfirmPassword.getText();

        if (username.isEmpty()) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Please enter username."
            );
            return;
        }

        if (password.isEmpty()) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Please enter password."
            );
            return;
        }

        if (!password.equals(confirmPassword)) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Passwords do not match."
            );
            return;
        }

        if (password.length() < 6) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Password must contain at least 6 characters."
            );
            return;
        }

        try {

            if (usernameExists(username)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Username already exists."
                );

                return;
            }

            String hashedPassword =
                    BCrypt.hashpw(password, BCrypt.gensalt());

            Connection connection =
                    DbConnection.getInstance().getConnection();

            String sql =
                    "INSERT INTO users " +
                            "(username, password, role) " +
                            "VALUES (?, ?, ?)";

            PreparedStatement pstm =
                    connection.prepareStatement(sql);

            pstm.setString(1, username);
            pstm.setString(2, hashedPassword);
            pstm.setString(3, "CASHIER");

            int affectedRows = pstm.executeUpdate();

            if (affectedRows > 0) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Cashier account created successfully!"
                );

                clearFields();

                loadCashiers();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed to create cashier account."
                );
            }

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Error: " + e.getMessage()
            );
        }
    }

    private boolean usernameExists(String username)
            throws SQLException, ClassNotFoundException {

        Connection connection =
                DbConnection.getInstance().getConnection();

        String sql =
                "SELECT username FROM users WHERE username = ?";

        PreparedStatement pstm =
                connection.prepareStatement(sql);

        pstm.setString(1, username);

        ResultSet resultSet =
                pstm.executeQuery();

        return resultSet.next();
    }

    private void loadCashiers() {

        ObservableList<CashierTm> cashierList =
                FXCollections.observableArrayList();

        try {

            Connection connection =
                    DbConnection.getInstance().getConnection();

            String sql =
                    "SELECT username, role " +
                            "FROM users " +
                            "WHERE role = 'CASHIER' " +
                            "ORDER BY username";

            PreparedStatement pstm =
                    connection.prepareStatement(sql);

            ResultSet resultSet =
                    pstm.executeQuery();

            while (resultSet.next()) {

                cashierList.add(
                        new CashierTm(
                                resultSet.getString("username"),
                                resultSet.getString("role")
                        )
                );
            }

            tblCashiers.setItems(cashierList);

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to load cashiers: " +
                            e.getMessage()
            );
        }
    }

    @FXML
    void btnDeleteOnAction(ActionEvent event) {

        CashierTm selectedCashier =
                tblCashiers
                        .getSelectionModel()
                        .getSelectedItem();

        if (selectedCashier == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Please select a cashier."
            );

            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Delete Cashier");
        confirmation.setHeaderText(null);

        confirmation.setContentText(
                "Are you sure you want to delete cashier '" +
                        selectedCashier.getUsername() +
                        "'?"
        );

        ButtonType result =
                confirmation
                        .showAndWait()
                        .orElse(ButtonType.CANCEL);

        if (result != ButtonType.OK) {
            return;
        }

        try {

            Connection connection =
                    DbConnection.getInstance().getConnection();

            String sql =
                    "DELETE FROM users " +
                            "WHERE username = ? " +
                            "AND role = 'CASHIER'";

            PreparedStatement pstm =
                    connection.prepareStatement(sql);

            pstm.setString(
                    1,
                    selectedCashier.getUsername()
            );

            int affectedRows =
                    pstm.executeUpdate();

            if (affectedRows > 0) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Cashier deleted successfully!"
                );

                loadCashiers();

            } else {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Cashier could not be deleted."
                );
            }

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Error: " + e.getMessage()
            );
        }
    }

    @FXML
    void btnClearOnAction(ActionEvent event) {
        clearFields();
    }

    private void clearFields() {

        txtUsername.clear();
        txtPassword.clear();
        txtConfirmPassword.clear();

        txtUsername.requestFocus();
    }

    private void showAlert(
            Alert.AlertType type,
            String message
    ) {

        Alert alert =
                new Alert(type);

        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
}