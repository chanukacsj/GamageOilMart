package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import lk.ijse.AutoCareCenter.Util.Regex;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.SupplierBO;
import lk.ijse.AutoCareCenter.dao.custom.Impl.SupplierDAOImpl;
import lk.ijse.AutoCareCenter.entity.Supplier;
import lk.ijse.AutoCareCenter.model.SupplierDTO;
import lk.ijse.AutoCareCenter.model.tm.MaterialsTm;
import lk.ijse.AutoCareCenter.model.tm.SupplierTm;

import java.sql.SQLException;
import java.util.ArrayList;

public class SupplierFormController {

    @FXML
    private TableColumn<?, ?> colAddress;

    @FXML
    private TableColumn<?, ?> colContact;

    @FXML
    private TableColumn<?, ?> colId;


    @FXML
    private TableColumn<?, ?> colName;

    @FXML
    private TableView<SupplierTm> tblSupplier;

    @FXML
    private TextField txtAddress;

    @FXML
    private TextField txtContact;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtId;

    @FXML
    private AnchorPane root;
    @FXML
    private Label lblId;

    Integer index;

    private EventHandler<KeyEvent> keyHandler;

    SupplierBO supplierBO = (SupplierBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.SUPPLIER);

    public void initialize() {
        setCellValueFactory();
        loadAllSupplier();
        loadNextId();
        setupFieldNavigation();
    }

    private void setCellValueFactory() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colContact.setCellValueFactory(new PropertyValueFactory<>("contact"));

    }

    @FXML
    void getSupplier(MouseEvent event) {
        index = tblSupplier.getSelectionModel().getSelectedIndex();
        if (index <= -1) {
            return;
        } else {
            lblId.setText(tblSupplier.getItems().get(index).getId());
            txtName.setText(tblSupplier.getItems().get(index).getName());
            txtAddress.setText(tblSupplier.getItems().get(index).getAddress());
            txtContact.setText(tblSupplier.getItems().get(index).getContact());
        }
    }

    private void loadNextId() {
        try {
            String currentId = supplierBO.currentId();
            String nextId = nextId(currentId);

            lblId.setText(nextId);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private String nextId(String currentId) {
        if (currentId != null && currentId.startsWith("S")) {
            String[] split = currentId.split("S");
            int id = 0;

            if (split.length > 1 && !split[1].isEmpty()) {
                id = Integer.parseInt(split[1]);
            }

            id++;
            return String.format("S%03d", id);
        }

        return "S001";
    }


    public void loadAllSupplier() {
        tblSupplier.getItems().clear();

        try {
            ArrayList<SupplierDTO> supplierDTOS = supplierBO.loadAll();

            for (SupplierDTO supplierDTO : supplierDTOS) {
                tblSupplier.getItems().add(new SupplierTm(supplierDTO.getId(), supplierDTO.getName(), supplierDTO.getContact(), supplierDTO.getAddress()));
            }

        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        } catch (ClassNotFoundException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }

    }

    private void clearFields() {

        txtName.setText("");
        txtAddress.setText("");
        txtContact.setText("");
        loadNextId();
    }

    @FXML
    void btnClearOnAction(ActionEvent event) {
        clearFields();

    }

//    @FXML
//    void get(MouseEvent event) {
//        index = tblSupplier.getSelectionModel().getSelectedIndex();
//        if (index <= -1) return;
//
//        SupplierTm tm = tblSupplier.getItems().get(index);
//        lblId.setText(tm.getId());
//        txtName.setText(tm.getName());
//        txtAddress.setText(tm.getAddress());
//        txtContact.setText(tm.getContact());
//
//    }

    @FXML
    void btnSaveOnAction(ActionEvent event) {

        String id = lblId.getText();
        String name = txtName.getText().trim();
        String address = txtAddress.getText().trim();
        String contact = txtContact.getText().trim();

        // =========================
        // VALIDATION
        // =========================

        if (name.isEmpty()) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Supplier name is required!"
            ).show();

            txtName.requestFocus();
            return;
        }

        if (contact.isEmpty()) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Contact number is required!"
            ).show();

            txtContact.requestFocus();
            return;
        }

        if (address.isEmpty()) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Address is required!"
            ).show();

            txtAddress.requestFocus();
            return;
        }

        // Sri Lankan phone number - 10 digits
        if (!contact.matches("\\d{10}")) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Contact number must contain exactly 10 digits!"
            ).show();

            txtContact.requestFocus();
            return;
        }

        // =========================
        // SAVE
        // =========================

        SupplierDTO supplierDTO =
                new SupplierDTO(id, name, address, contact);

        try {

            boolean isSaved = supplierBO.save(supplierDTO);

            if (isSaved) {
                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Supplier saved successfully!"
                ).show();

                loadAllSupplier();
                clearFields();
                txtName.requestFocus();
            }

        } catch (SQLException e) {

            new Alert(
                    Alert.AlertType.ERROR,
                    e.getMessage()
            ).show();

        } catch (ClassNotFoundException e) {

            throw new RuntimeException(e);

        } catch (Exception e) {

            new Alert(
                    Alert.AlertType.ERROR,
                    "Failed to save supplier!"
            ).show();

            e.printStackTrace();
        }
    }
    @FXML
    void btnUpdateOnAction(ActionEvent event) {

        String id = lblId.getText();
        String name = txtName.getText();
        String address = txtAddress.getText();
        String contact = txtContact.getText();

        SupplierDTO supplierDTO = new SupplierDTO(id, name, address, contact);
            try {
                boolean isUpdated = supplierBO.update(supplierDTO);
                if (isUpdated) {
                    new Alert(Alert.AlertType.CONFIRMATION, "supplier updated!").show();
                }
            } catch (SQLException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }

        loadAllSupplier();
        clearFields();
    }
    private void setupFieldNavigation() {

        txtName.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER ||
                    event.getCode() == KeyCode.DOWN) {

                txtContact.requestFocus();
                event.consume();
            }
        });

        txtContact.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.ENTER ||
                    event.getCode() == KeyCode.DOWN) {

                txtAddress.requestFocus();
                event.consume();

            } else if (event.getCode() == KeyCode.UP) {

                txtName.requestFocus();
                event.consume();
            }
        });

        txtAddress.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.UP) {

                txtContact.requestFocus();
                event.consume();

            } else if (event.getCode() == KeyCode.ENTER) {

                btnSaveOnAction(new ActionEvent());
                event.consume();
            }
        });
    }
    @FXML
    void txtSearchOnAction(ActionEvent event) {
        String id = txtContact.getText();

        try {
            Supplier supplierDTO = supplierBO.searchById(id);

            if (supplierDTO != null) {
                lblId.setText(supplierDTO.getId());
                txtName.setText(supplierDTO.getName());
                txtAddress.setText(supplierDTO.getAddress());
                txtContact.setText(supplierDTO.getContact());
            }
        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

    }

    @FXML
    public void btnDeleteOnAction(ActionEvent event) {
        String id = lblId.getText();

        // Check if a supplier is selected
        if (id == null || id.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please select a supplier to delete!").show();
            return;
        }

        // Confirmation alert
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("Are you sure you want to delete this supplier?");

        // Wait for user choice
        ButtonType result = confirmAlert.showAndWait().orElse(ButtonType.CANCEL);

        if (result == ButtonType.OK) {
            try {
                boolean isDeleted = supplierBO.delete(id);

                if (isDeleted) {
                    new Alert(Alert.AlertType.INFORMATION, "Supplier deleted successfully!").show();
                    loadAllSupplier();
                    clearFields();
                    loadNextId();
                } else {
                    new Alert(Alert.AlertType.WARNING, "Delete failed. Supplier may not exist!").show();
                }

            } catch (SQLException | ClassNotFoundException e) {
                new Alert(Alert.AlertType.ERROR, "Error while deleting supplier: " + e.getMessage()).show();
            }

        } else {
            new Alert(Alert.AlertType.INFORMATION, "Delete cancelled.").show();
        }
    }



    public void onClose() {
        System.out.println("On close");
        if (keyHandler != null && lblId.getScene() != null) {
            lblId.getScene().removeEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        }
    }

}
