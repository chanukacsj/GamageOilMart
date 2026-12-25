package lk.ijse.AutoCareCenter.controller;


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
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class OilFormController {

    @FXML
    private TableView<MaterialsTm> tblMaterial;

    @FXML
    private TableColumn<?, ?> colCode, colDescription, colUnitPrice, colQtyOnHand, colSupId, colBrand, colDate, colStatus, colBarcode,colUnitCost, colWholesalePrice;

    @FXML
    private ComboBox<SupplierDTO> cmbSupId;

    @FXML
    private TextField txtBarcode;

    @FXML
    private TextField txtDescription, txtUnitPrice, txtQtyOnHand, txtBrand;

    @FXML
    private TextField txtWholesalePrice;

    @FXML
    private TextField txtUnitCost;

    @FXML
    private Label lblId;

    @FXML
    private TextField txtSearchDescription;

    @FXML
    private AnchorPane root;

    private EventHandler<KeyEvent> keyHandler;

    private final MaterialDetailBO materialDetailBO =
            (MaterialDetailBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIALDETAILS);
    private final MaterialBO materialBO =
            (MaterialBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIAL);

    private Integer index;
    private String selectedMaterialCode;
    private final ObservableList<MaterialsTm> allMaterials = FXCollections.observableArrayList();
    private MaterialDescriptionSuggestions descriptionSuggestions;

    public void initialize() {
        setCellValueFactory();
        descriptionSuggestions = new MaterialDescriptionSuggestions(txtDescription, txtSearchDescription, tblMaterial, allMaterials);
        loadNextId();
        loadAllOilMaterials();
        getSupplierIds();

        setupFieldNavigation();

        Platform.runLater(() -> {

            txtBarcode.requestFocus();

            if (lblId.getScene() != null &&
                    lblId.getScene().getWindow() != null) {

                lblId.getScene()
                        .getWindow()
                        .setOnHidden(event -> onClose());
            }
        });
    }

    private void setCellValueFactory() {
        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colQtyOnHand.setCellValueFactory(new PropertyValueFactory<>("qtyOnHand"));
        ((TableColumn<MaterialsTm, Number>) colQtyOnHand)
                .setCellFactory(column -> new TableCell<>() {

                    @Override
                    protected void updateItem(
                            Number item,
                            boolean empty
                    ) {
                        super.updateItem(item, empty);

                        if (empty || item == null) {
                            setText(null);
                        } else {

                            double liters =
                                    item.doubleValue() / 1000.0;

                            setText(
                                    String.format("%.3f L", liters)
                            );
                        }
                    }
                });
        colSupId.setCellValueFactory(new PropertyValueFactory<>("supId"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("addedDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colUnitCost.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colWholesalePrice.setCellValueFactory(new PropertyValueFactory<>("wholesalePrice"));
    }

//    private void loadNextId() {
//        try {
//            String currentId = materialDetailBO.currentId();
//            System.out.println("currentId = " + currentId);
//            String nextId = nextId(currentId);
//            System.out.println("nextId = " + nextId);
//            lblId.setText(nextId);
//        } catch (SQLException | ClassNotFoundException e) {
//            throw new RuntimeException(e);
//        }
//    }

//    private String nextId(String currentId) {
//        if (currentId != null) {
//            String[] split = currentId.split("M");
//            int id = Integer.parseInt(split[1]);
//            return "M" + ++id;
//        }
//        return "M1";
//    }

    private void loadNextId() {
        try {

            String nextId =
                    materialDetailBO.getNextCodeByCategory("Oil");

            lblId.setText(nextId);

            System.out.println("Next Oil ID = " + nextId);

        } catch (SQLException | ClassNotFoundException e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Failed to generate Oil ID!"
            ).show();
        }
    }
    private void setupFieldNavigation() {

        List<Control> fields = List.of(
                txtBarcode,
                txtDescription,
                cmbSupId,
                txtBrand,
                txtUnitPrice,
                txtQtyOnHand,
                txtUnitCost,
                txtWholesalePrice
        );

        for (int i = 0; i < fields.size(); i++) {

            Control current = fields.get(i);
            final int index = i;

            current.addEventFilter(KeyEvent.KEY_PRESSED, event -> {

                // ==============================
                // ENTER
                // ==============================
                if (event.getCode() == KeyCode.ENTER) {

                    // Last field -> SAVE
                    if (index == fields.size() - 1) {

                        btnSaveOnAction(new ActionEvent());

                    } else {

                        // Next field
                        fields.get(index + 1).requestFocus();
                    }

                    event.consume();
                }

                // ==============================
                // DOWN -> NEXT FIELD
                // ==============================
                else if (event.getCode() == KeyCode.DOWN) {

                    if (index < fields.size() - 1) {
                        fields.get(index + 1).requestFocus();
                    }

                    event.consume();
                }

                // ==============================
                // UP -> PREVIOUS FIELD
                // ==============================
                else if (event.getCode() == KeyCode.UP) {

                    if (index > 0) {
                        fields.get(index - 1).requestFocus();
                    }

                    event.consume();
                }
            });
        }
    }

    private void loadAllOilMaterials() {
        allMaterials.clear();

        try {
            ArrayList<MaterialDetailsDTO> all = materialDetailBO.loadAllByCategory("Oil");
            for (MaterialDetailsDTO dto : all) {
                allMaterials.add(new MaterialsTm(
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
        selectedMaterialCode = tm.getCode();
        lblId.setText(tm.getCode());
        txtDescription.setText(tm.getDescription());
        txtUnitPrice.setText(String.valueOf(tm.getUnitPrice()));
        double liters =
                tm.getQtyOnHand() / 1000.0;

        txtQtyOnHand.setText(
                String.valueOf(liters)
        );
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
        if (MaterialDescriptionSuggestions.hasExistingCode(allMaterials, lblId.getText())) {
            new Alert(Alert.AlertType.WARNING, "This item already exists. Use Update to save changes.").show();
            return;
        }

        if (!validateForm()) {
            return;
        }

        String barcode = txtBarcode.getText() == null
                ? ""
                : txtBarcode.getText().trim();

        // ==============================
        // CHECK DUPLICATE BARCODE
        // ==============================
        if (!barcode.isEmpty()) {
            try {
                MaterialDetailsDTO existing =
                        materialDetailBO.findByBarcode(barcode);

                if (existing != null) {
                    new Alert(
                            Alert.AlertType.WARNING,
                            "This barcode already exists for material: "
                                    + existing.getDescription()
                    ).show();

                    return;
                }

            } catch (Exception e) {
                e.printStackTrace();

                new Alert(
                        Alert.AlertType.ERROR,
                        "Barcode check failed"
                ).show();

                return;
            }
        }

        if (barcode.isBlank()) {
            barcode = null;
        }

        String code = lblId.getText();

        SupplierDTO selectedSupplier = cmbSupId.getValue();

        String supId = selectedSupplier != null
                ? selectedSupplier.getId()
                : null;

        String description =
                txtDescription.getText().trim();

        String category = "Oil";

        String brand =
                txtBrand.getText().trim();

        double unitPrice =
                Double.parseDouble(
                        txtUnitPrice.getText().trim()
                );

        // ==========================================
        // USER ENTERS LITERS
        // DATABASE STORES MILLILITERS
        // Example:
        // 200 L  -> 200000 ML
        // 1.5 L  -> 1500 ML
        // 0.5 L  -> 500 ML
        // ==========================================
        double enteredLiters =
                Double.parseDouble(
                        txtQtyOnHand.getText().trim()
                );

        int qtyOnHand =
                (int) Math.round(
                        enteredLiters * 1000
                );

        String addedDate =
                LocalDate.now().toString();

        String status = "Active";

        double unitCost =
                Double.parseDouble(
                        txtUnitCost.getText().trim()
                );

        double wholesalePrice =
                Double.parseDouble(
                        txtWholesalePrice.getText().trim()
                );

        MaterialDetailsDTO detailsDTO =
                new MaterialDetailsDTO(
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

            boolean isDetailSaved =
                    materialDetailBO.save(detailsDTO);

            if (isDetailSaved) {

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Oil item saved successfully!\n"
                                + "Stock: "
                                + enteredLiters
                                + " L"
                ).show();

                loadAllOilMaterials();

                clearFields();

                loadNextId();

                txtBarcode.setEditable(true);
            }

        } catch (SQLException |
                 ClassNotFoundException e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    e.getMessage()
            ).show();

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Failed to save Oil item."
            ).show();
        }
    }

    @FXML
    void btnAddSupplierOnAction(ActionEvent event) {

        try {

            FXMLLoader loader =
                    new FXMLLoader(
                            getClass().getResource(
                                    "/view/quick_supplier_form.fxml"
                            )
                    );

            Parent popupRoot =
                    loader.load();

            QuickSupplierController controller =
                    loader.getController();

            Stage stage = new Stage();

            stage.setTitle("Quick Add Supplier");

            stage.setScene(
                    new Scene(popupRoot)
            );

            stage.initModality(
                    Modality.APPLICATION_MODAL
            );

            stage.setResizable(false);

            // Wait until popup closes
            stage.showAndWait();

            // ==================================
            // GET NEWLY SAVED SUPPLIER
            // ==================================

            SupplierDTO newSupplier =
                    controller.getSavedSupplier();

            if (newSupplier != null) {

                // Refresh ComboBox from database
                getSupplierIds();

                // ==================================
                // AUTO SELECT NEW SUPPLIER
                // ==================================

                for (SupplierDTO supplier :
                        cmbSupId.getItems()) {

                    if (supplier.getId().equals(
                            newSupplier.getId()
                    )) {

                        cmbSupId.setValue(supplier);
                        break;
                    }
                }
            }

        } catch (IOException e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Unable to open Quick Supplier form!\n"
                            + e.getMessage()
            ).show();
        }
    }


    @FXML
    void btnUpdateOnAction(ActionEvent event) {

        if (!validateForm()) {
            return;
        }

        MaterialsTm selected =
                tblMaterial.getSelectionModel().getSelectedItem();

        if (selected == null && selectedMaterialCode == null) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Please select an Oil item to update!"
            ).show();
            return;
        }

        String code = selectedMaterialCode != null ? selectedMaterialCode : selected.getCode();

        try {
            SupplierDTO supplier = cmbSupId.getValue();

            String supId = supplier.getId();
            String description = txtDescription.getText().trim();
            String brand = txtBrand.getText().trim();

            double unitPrice =
                    Double.parseDouble(txtUnitPrice.getText().trim());

            double enteredLiters =
                    Double.parseDouble(txtQtyOnHand.getText().trim());

            int qtyOnHand =
                    (int) Math.round(enteredLiters * 1000);

            double unitCost =
                    Double.parseDouble(txtUnitCost.getText().trim());

            double wholesalePrice =
                    Double.parseDouble(txtWholesalePrice.getText().trim());

            String barcode = txtBarcode.getText() == null
                    ? null
                    : txtBarcode.getText().trim();

            if (barcode != null && barcode.isEmpty()) {
                barcode = null;
            }

            MaterialDetailsDTO detailsDTO =
                    new MaterialDetailsDTO(
                            code,
                            supId,
                            description,
                            unitPrice,
                            qtyOnHand,
                            "Oil",
                            brand,
                            LocalDate.now().toString(),
                            "Active",
                            barcode,
                            unitCost,
                            wholesalePrice
                    );

            boolean updated = materialDetailBO.update(detailsDTO);

            if (updated) {
                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Oil item updated successfully!"
                ).show();

                loadAllOilMaterials();
                clearFields();
                tblMaterial.getSelectionModel().clearSelection();
                loadNextId();

            } else {
                new Alert(
                        Alert.AlertType.WARNING,
                        "Update failed! Please check the material code."
                ).show();
            }

        } catch (Exception e) {
            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Update failed: " + e.getMessage()
            ).show();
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
        selectedMaterialCode = null;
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

        selectedMaterialCode = dto.getCode();
        lblId.setText(dto.getCode());
        txtDescription.setText(dto.getDescription());
        txtUnitPrice.setText(String.valueOf(dto.getUnitPrice()));
        double liters =
                dto.getQtyOnHand() / 1000.0;

        txtQtyOnHand.setText(
                String.valueOf(liters)
        );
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
            AnchorPane.setTopAnchor(Newroot, 0.0);
            AnchorPane.setBottomAnchor(Newroot, 0.0);
            AnchorPane.setLeftAnchor(Newroot, 0.0);
            AnchorPane.setRightAnchor(Newroot, 0.0);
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
        descriptionSuggestions.filter(searchText);
        if (MaterialDescriptionSuggestions.matchingItems(allMaterials, searchText).isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No results found for '" + searchText + "'").show();
        }
    }

    @FXML
    void btnResetOnAction(ActionEvent event) {
        txtSearchDescription.clear();
        loadAllOilMaterials();
        descriptionSuggestions.filter(txtDescription.getText());
    }

    @FXML
    void txtDescriptionOnKeyReleased(KeyEvent event) {
        descriptionSuggestions.filter(txtSearchDescription.getText());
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
            double qty =
                    Double.parseDouble(
                            txtQtyOnHand.getText().trim()
                    );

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
