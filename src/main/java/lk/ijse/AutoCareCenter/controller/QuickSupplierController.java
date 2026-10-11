package lk.ijse.AutoCareCenter.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.SupplierBO;
import lk.ijse.AutoCareCenter.model.SupplierDTO;

public class QuickSupplierController {

    @FXML
    private Label lblSupplierId;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtAddress;

    @FXML
    private TextField txtContact;

    private final SupplierBO supplierBO =
            (SupplierBO) BOFactory.getBoFactory()
                    .getBO(BOFactory.BOTypes.SUPPLIER);

    private SupplierDTO savedSupplier;

    public void initialize() {
        loadNextId();
    }

    private void loadNextId() {

        try {

            String currentId = supplierBO.currentId();

            lblSupplierId.setText(
                    generateNextId(currentId)
            );

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Failed to generate Supplier ID!"
            ).show();
        }
    }

    private String generateNextId(String currentId) {

        if (currentId != null &&
                currentId.startsWith("S")) {

            String numberPart =
                    currentId.substring(1);

            if (!numberPart.isEmpty()) {

                int number =
                        Integer.parseInt(numberPart);

                return String.format(
                        "S%03d",
                        number + 1
                );
            }
        }

        return "S001";
    }

    @FXML
    void btnSaveOnAction(ActionEvent event) {

        String id =
                lblSupplierId.getText();

        String name =
                txtName.getText() == null
                        ? ""
                        : txtName.getText().trim();

        String address =
                txtAddress.getText() == null
                        ? ""
                        : txtAddress.getText().trim();

        String contact =
                txtContact.getText() == null
                        ? ""
                        : txtContact.getText().trim();

        // ============================
        // VALIDATION
        // ============================

        if (name.isEmpty()) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Please enter supplier name!"
            ).show();

            txtName.requestFocus();
            return;
        }

        if (address.isEmpty()) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Please enter supplier address!"
            ).show();

            txtAddress.requestFocus();
            return;
        }

        if (contact.isEmpty()) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Please enter contact number!"
            ).show();

            txtContact.requestFocus();
            return;
        }

        SupplierDTO supplier =
                new SupplierDTO(
                        id,
                        name,
                        address,
                        contact
                );

        try {

            boolean saved =
                    supplierBO.save(supplier);

            if (saved) {

                // Keep newly created supplier
                // so OilFormController can select it
                savedSupplier = supplier;

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Supplier saved successfully!"
                ).showAndWait();

                closeWindow();
            }

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Supplier save failed!\n"
                            + e.getMessage()
            ).show();
        }
    }

    @FXML
    void btnCancelOnAction(ActionEvent event) {
        closeWindow();
    }

    private void closeWindow() {

        Stage stage =
                (Stage) txtName
                        .getScene()
                        .getWindow();

        stage.close();
    }

    public SupplierDTO getSavedSupplier() {
        return savedSupplier;
    }
}