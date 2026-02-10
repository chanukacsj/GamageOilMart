package lk.ijse.AutoCareCenter.controller;

import com.jfoenix.controls.JFXComboBox;
import com.jfoenix.controls.JFXTextField;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import lk.ijse.AutoCareCenter.Util.Regex;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.MaterialBO;
import lk.ijse.AutoCareCenter.bo.custom.MaterialDetailBO;
import lk.ijse.AutoCareCenter.model.MaterialDetailsDTO;
import lk.ijse.AutoCareCenter.model.MaterialsDTO;
import lk.ijse.AutoCareCenter.model.SupplierDTO;
import lk.ijse.AutoCareCenter.model.tm.MaterialsTm;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OilFormController {

    @FXML
    private TableView<MaterialsTm> tblMaterial;

    @FXML
    private TableColumn<?, ?> colCode, colDescription, colUnitPrice, colQtyOnHand, colSupId, colBrand, colDate, colStatus, colBarcode,colUnitCost, colWholesalePrice;

    @FXML
    private JFXComboBox<SupplierDTO> cmbSupId;

    @FXML
    private JFXTextField txtBarcode;

    @FXML
    private JFXTextField txtDescription, txtUnitPrice, txtQtyOnHand, txtBrand;

    @FXML
    private JFXTextField txtWholesalePrice;

    @FXML
    private JFXTextField txtUnitCost;

    @FXML
    private Label lblId;

    @FXML
    private JFXTextField txtSearchDescription;

    @FXML
    private AnchorPane root;

    private EventHandler<KeyEvent> keyHandler;

    private final MaterialDetailBO materialDetailBO =
            (MaterialDetailBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIALDETAILS);
    private final MaterialBO materialBO =
            (MaterialBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIAL);

    private Integer index;

    public void initialize() {
        setCellValueFactory();
        loadNextId();
        loadAllOilMaterials();
        getSupplierIds();
        setupKeyListeners();
        Platform.runLater(() -> {
            lblId.getScene().getWindow().setOnHidden(event -> onClose());
        });

    }

    private void setCellValueFactory() {
        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colQtyOnHand.setCellValueFactory(new PropertyValueFactory<>("qtyOnHand"));
        colSupId.setCellValueFactory(new PropertyValueFactory<>("supId"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("addedDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colUnitCost.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colWholesalePrice.setCellValueFactory(new PropertyValueFactory<>("wholesalePrice"));
    }

    private void loadNextId() {
        try {
            String currentId = materialDetailBO.currentId();
            System.out.println("currentId = " + currentId);
            String nextId = nextId(currentId);
            System.out.println("nextId = " + nextId);
            lblId.setText(nextId);
        } catch (SQLException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private String nextId(String currentId) {
        if (currentId != null) {
            String[] split = currentId.split("M");
            int id = Integer.parseInt(split[1]);
            return "M" + ++id;
        }
        return "M1";
    }

    private void loadAllOilMaterials() {
        tblMaterial.getItems().clear();

        try {
            ArrayList<MaterialDetailsDTO> all = materialDetailBO.loadAllByCategory("Oil");
            for (MaterialDetailsDTO dto : all) {
                tblMaterial.getItems().add(new MaterialsTm(
                        dto.getCode(),
                        dto.getSupId(),
                        dto.getDescription(),
                        dto.getUnitPrice(),
                        dto.getQtyOnHand(),
                        dto.getCategory(),
                        dto.getBrand(),
                        dto.getAddedDate(),
                        dto.getStatus(),
                        dto.getBarcode(),
                        dto.getUnitCost(),
                        dto.getWholesalePrice()
                ));
            }
        } catch (SQLException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    @FXML
    void getMaterials(MouseEvent event) {
        index = tblMaterial.getSelectionModel().getSelectedIndex();
        if (index <= -1) return;

        MaterialsTm tm = tblMaterial.getItems().get(index);
        lblId.setText(tm.getCode());
        txtDescription.setText(tm.getDescription());
        txtUnitPrice.setText(String.valueOf(tm.getUnitPrice()));
        txtQtyOnHand.setText(String.valueOf(tm.getQtyOnHand()));
        txtBrand.setText(tm.getBrand());
        txtUnitCost.setText(String.valueOf(tm.getUnitCost()));
        txtWholesalePrice.setText(String.valueOf(tm.getWholesalePrice()));
        txtBarcode.setText(tm.getBarcode());

        for (SupplierDTO supplier : cmbSupId.getItems()) {
            if (supplier.getId().equals(tm.getSupId())) {
                cmbSupId.setValue(supplier);
                break;
            }
        }
        txtBrand.setText(tm.getBrand());
    }

    @FXML
    void btnSaveOnAction(ActionEvent event) {

        if (!validateForm()) return;

        String barcode = txtBarcode.getText() == null
                ? ""
                : txtBarcode.getText().trim();

        if (!barcode.isEmpty()) {
            try {
                MaterialDetailsDTO existing =
                        materialDetailBO.findByBarcode(barcode);

                if (existing != null) {
                    new Alert(Alert.AlertType.WARNING,
                            "This barcode already exists for material: "
                                    + existing.getDescription()).show();
                    return;
                }

            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR,
                        "Barcode check failed").show();
                return;
            }
        }

        if (barcode.isBlank()) {
            barcode = null;
        }
        String code = lblId.getText();
        SupplierDTO selectedSupplier = cmbSupId.getValue();
        String supId = selectedSupplier != null ? selectedSupplier.getId() : null;
        String description = txtDescription.getText();
        String category = "Oil";
        String brand = txtBrand.getText();
        double unitPrice = Double.parseDouble(txtUnitPrice.getText().trim());
        int qtyOnHand = Integer.parseInt(txtQtyOnHand.getText().trim());
        String addedDate = LocalDate.now().toString();
        String status = "Active";
        double unitCost = Double.parseDouble(txtUnitCost.getText().trim());
        double wholesalePrice = Double.parseDouble(txtWholesalePrice.getText().trim());

        MaterialsDTO materialsDTO = new MaterialsDTO(code);
        MaterialDetailsDTO detailsDTO = new MaterialDetailsDTO(
                code,
                supId,
                description,
                unitPrice,
                qtyOnHand,
                category,
                brand,
                addedDate,
                status,
                barcode,
                unitCost,
                wholesalePrice
        );

        try {
            boolean isDetailSaved = materialDetailBO.save(detailsDTO);
            if (isDetailSaved) {
                new Alert(Alert.AlertType.INFORMATION, "Oil item saved successfully!").show();
                loadAllOilMaterials();
                clearFields();
                loadNextId();
                txtBarcode.setEditable(true);
            }
        } catch (SQLException | ClassNotFoundException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    @FXML
    void btnUpdateOnAction(ActionEvent event) {

        if (!validateForm()) return;

        String code = lblId.getText();
        SupplierDTO selectedSupplier = cmbSupId.getValue();
        String supId = selectedSupplier != null ? selectedSupplier.getId() : null;
        String description = txtDescription.getText();
        String brand = txtBrand.getText();
        double unitPrice = Double.parseDouble(txtUnitPrice.getText().trim());
        int qtyOnHand = Integer.parseInt(txtQtyOnHand.getText().trim());
        double unitCost = Double.parseDouble(txtUnitCost.getText().trim());
        double wholesalePrice = Double.parseDouble(txtWholesalePrice.getText().trim());

        MaterialDetailsDTO detailsDTO = new MaterialDetailsDTO(code, supId, description, unitPrice, qtyOnHand, "Tyres", brand, LocalDate.now().toString(), "Active",txtBarcode.getText(), unitCost, wholesalePrice);

        if (isValid()) {
            try {
                boolean isUpdated = materialDetailBO.update(detailsDTO);
                if (isUpdated) {
                    new Alert(Alert.AlertType.INFORMATION, "Oil item updated!").show();
                    loadAllOilMaterials();
                    clearFields();
                    loadNextId();
                }
            } catch (SQLException | ClassNotFoundException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
            }
        }
    }


    @FXML
    void btnDeleteOnAction(ActionEvent event) {
        String code = lblId.getText();

        // Check if a code is selected
        if (code == null || code.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please select an item to delete!").show();
            return;
        }

        // Confirmation alert
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("Are you sure you want to delete this Oil item?");

        // Wait for user choice
        ButtonType result = confirmAlert.showAndWait().orElse(ButtonType.CANCEL);

        if (result == ButtonType.OK) {
            try {
                boolean isDeleted = materialDetailBO.delete(code);
                if (isDeleted) {
                    new Alert(Alert.AlertType.INFORMATION, "Oil item deleted successfully!").show();
                    loadAllOilMaterials();
                    clearFields();
                    loadNextId();
                } else {
                    new Alert(Alert.AlertType.WARNING, "Delete failed. Item may not exist!").show();
                }
            } catch (SQLException | ClassNotFoundException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
            }
        } else {
            new Alert(Alert.AlertType.INFORMATION, "Delete cancelled.").show();
        }
    }


    @FXML
    void btnClearOnAction(ActionEvent event) {
        clearFields();
    }

    private void clearFields() {
        loadNextId();
        txtDescription.clear();
        txtQtyOnHand.clear();
        txtUnitPrice.clear();
        txtUnitCost.clear();
        txtWholesalePrice.clear();
        txtBrand.clear();
        cmbSupId.setValue(null);
        txtBarcode.clear();
        txtBarcode.setEditable(true);
    }
    @FXML
    void txtBarcodeOnAction() {

        String barcode = txtBarcode.getText().trim();
        if (barcode.isEmpty()) return;

        try {
            MaterialDetailsDTO material =
                    materialDetailBO.findByBarcode(barcode);

            if (material != null) {
                loadMaterialToForm(material);

                new Alert(Alert.AlertType.INFORMATION,
                        "Existing Oil loaded").show();
            } else {
                prepareNewMaterial(barcode);
            }

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR,
                    "Barcode check failed").show();
        }
    }
    private void loadMaterialToForm(MaterialDetailsDTO dto) {

        lblId.setText(dto.getCode());
        txtDescription.setText(dto.getDescription());
        txtUnitPrice.setText(String.valueOf(dto.getUnitPrice()));
        txtQtyOnHand.setText(String.valueOf(dto.getQtyOnHand()));
        txtBrand.setText(dto.getBrand());
        txtUnitCost.setText(String.valueOf(dto.getUnitCost()));
        txtWholesalePrice.setText(String.valueOf(dto.getWholesalePrice()));
        txtBarcode.setText(dto.getBarcode());

        for (SupplierDTO s : cmbSupId.getItems()) {
            if (s.getId().equals(dto.getSupId())) {
                cmbSupId.setValue(s);
                break;
            }
        }
    }
    private void prepareNewMaterial(String barcode) {

        clearFields();
        loadNextId();

        txtBarcode.setText(barcode);
        txtBarcode.setEditable(false);

        txtDescription.requestFocus();

        new Alert(Alert.AlertType.INFORMATION,
                "New Oil Item — enter details & Save").show();
    }

    @FXML
    void codeSearchOnAction(ActionEvent event) {
        System.out.println("Code search button clicked!");
    }

    private void setupKeyListeners() {
        Platform.runLater(() -> {
            keyHandler = event -> {
                if (event.getCode() == KeyCode.ENTER) {

                    if (!txtBarcode.isFocused()) {
                        btnSaveOnAction(new ActionEvent());
                    }
                }
                else if (event.getCode() == KeyCode.DELETE) {
                    btnDeleteOnAction(new ActionEvent());
                }
            };
            lblId.getScene().addEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        });
    }

    private void getSupplierIds() {
        ObservableList<SupplierDTO> obList = FXCollections.observableArrayList();

        try {
            List<SupplierDTO> supplierList = materialBO.getAllSuppliers();

            obList.addAll(supplierList);
            cmbSupId.setItems(obList);

            cmbSupId.setCellFactory(param -> new ListCell<>() {
                @Override
                protected void updateItem(SupplierDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName());
                }
            });

            cmbSupId.setButtonCell(new ListCell<>() {
                protected void updateItem(SupplierDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName());
                }
            });

        } catch (SQLException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }


    public boolean isValid() {
        return Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtUnitPrice)
                && Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtQtyOnHand);
    }
    private void setUi(String fileName) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/view/" + fileName));
        Pane Newroot = fxmlLoader.load();
        try {
            root.getChildren().clear();
            root.getChildren().setAll(Newroot);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void txtPriceOnKeyReleased(KeyEvent event) {
        Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtUnitPrice);
    }

    @FXML
    void txtQtyOnKeyReleased(KeyEvent event) {
        Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtQtyOnHand);
    }

    public void txtIDOnKeyReleased(KeyEvent keyEvent) {
    }

    public void btnBackOnAction(ActionEvent actionEvent) throws IOException {
        if (keyHandler != null && lblId.getScene() != null) {
            lblId.getScene().removeEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        }
        setUi("oils_form.fxml");
    }



    @FXML
    void btnSearchOnAction(ActionEvent event) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllOilMaterials();
            return;
        }

        ObservableList<MaterialsTm> filteredList = FXCollections.observableArrayList();

        for (MaterialsTm tm : tblMaterial.getItems()) {
            if (tm.getDescription().toLowerCase().contains(searchText)) {
                filteredList.add(tm);
            }
        }

        tblMaterial.setItems(filteredList);

        if (filteredList.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No results found for '" + searchText + "'").show();
        }
    }

    @FXML
    void btnResetOnAction(ActionEvent event) {
        txtSearchDescription.clear();
        loadAllOilMaterials();
    }

    @FXML
    void txtDescriptionOnKeyReleased(KeyEvent event) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllOilMaterials();
            return;
        }

        ObservableList<MaterialsTm> filteredList = FXCollections.observableArrayList();
        for (MaterialsTm tm : tblMaterial.getItems()) {
            if (tm.getDescription().toLowerCase().contains(searchText)) {
                filteredList.add(tm);
            }
        }
        tblMaterial.setItems(filteredList);
    }
    public void onClose() {
        System.out.println("On close Oil Form");
        if (keyHandler != null && lblId.getScene() != null) {
            lblId.getScene().removeEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        }
    }


    @FXML
    void btnPrintBarcodeOnAction(ActionEvent event) {

        MaterialsTm selected =
                tblMaterial.getSelectionModel().getSelectedItem();

        if (selected == null) {
            new Alert(Alert.AlertType.WARNING,
                    "Please select an item first!").show();
            return;
        }

        String barcode = selected.getBarcode();
        try {
            BarcodeUtil.printBarcode(barcode);

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR,
                    "Barcode print failed!").show();
        }
    }
    private boolean validateForm() {

        if (cmbSupId.getValue() == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a supplier").show();
            return false;
        }

        if (txtDescription.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Description is required").show();
            txtDescription.requestFocus();
            return false;
        }

        if (txtBrand.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Brand is required").show();
            txtBrand.requestFocus();
            return false;
        }

        if (txtUnitPrice.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Unit Price is required").show();
            txtUnitPrice.requestFocus();
            return false;
        }

        if (txtQtyOnHand.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Quantity is required").show();
            txtQtyOnHand.requestFocus();
            return false;
        }

        if (txtUnitCost.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Unit Cost is required").show();
            txtUnitCost.requestFocus();
            return false;
        }

        if (txtWholesalePrice.getText().isBlank()) {
            new Alert(Alert.AlertType.WARNING, "Wholesale Price is required").show();
            txtWholesalePrice.requestFocus();
            return false;
        }

        try {
            double price = Double.parseDouble(txtUnitPrice.getText().trim());
            double cost = Double.parseDouble(txtUnitCost.getText().trim());
            double wholesale = Double.parseDouble(txtWholesalePrice.getText().trim());
            int qty = Integer.parseInt(txtQtyOnHand.getText().trim());

            if (price < 0 || cost < 0 || wholesale < 0 || qty < 0) {
                new Alert(Alert.AlertType.WARNING, "Values cannot be negative").show();
                return false;
            }

        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.ERROR,
                    "Price / Qty fields must be valid numbers").show();
            return false;
        }

        return true;
    }
}
