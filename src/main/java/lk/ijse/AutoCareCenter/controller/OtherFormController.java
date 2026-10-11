package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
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

public class OtherFormController {

    @FXML
    private TableView<MaterialsTm> tblMaterial;

    @FXML
    private TableColumn<?, ?> colCode, colBarcode, colDescription, colUnitPrice, colQtyOnHand, colSupId, colBrand, colDate, colStatus,colUnitCost, colWholesalePrice;

    @FXML
    private ComboBox<SupplierDTO> cmbSupId;

    @FXML
    private TextField txtDescription, txtUnitPrice, txtQtyOnHand, txtBrand, txtSearchDescription;

    @FXML
    private TextField txtBarcode;

    @FXML
    private Label lblId;

    @FXML
    private AnchorPane root;

    @FXML
    private TextField txtWholesalePrice;

    @FXML
    private TextField txtUnitCost;

    private EventHandler<KeyEvent> keyHandler;

    private final MaterialDetailBO materialDetailBO =
            (MaterialDetailBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIALDETAILS);

    private final MaterialBO materialBO =
            (MaterialBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIAL);

    private Integer index;


    public void initialize() {
        setCellValueFactory();
        loadNextId();
        loadAllOther();
        loadSuppliers();
        setupFieldNavigation();

        Platform.runLater(() -> {

            // Page open වෙද්දි Barcode field එකට focus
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
        colSupId.setCellValueFactory(new PropertyValueFactory<>("supId"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("addedDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colUnitCost.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colWholesalePrice.setCellValueFactory(new PropertyValueFactory<>("wholesalePrice"));
    }

    // Other form/controller
    private void loadNextId() {
        try {
            lblId.setText(
                    materialDetailBO.getNextCodeByCategory("Other")
            );
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR,
                    "Failed to generate Other ID!").show();
        }
    }

    private void loadAllOther() {
        tblMaterial.getItems().clear();
        try {
            ArrayList<MaterialDetailsDTO> all = materialDetailBO.loadAllByCategory("Other");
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
        } catch (Exception e) {
            e.printStackTrace();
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


        for (SupplierDTO s : cmbSupId.getItems()) {
            if (s.getId().equals(tm.getSupId())) {
                cmbSupId.setValue(s);
                break;
            }
        }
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
        String category = "Other";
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
                new Alert(Alert.AlertType.INFORMATION, "item saved successfully!").show();
                loadAllOther();
                clearFields();
                loadNextId();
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


        MaterialDetailsDTO dto = new MaterialDetailsDTO(
                lblId.getText(),
                cmbSupId.getValue() != null ? cmbSupId.getValue().getId() : null,
                txtDescription.getText(),
                Double.parseDouble(txtUnitPrice.getText().trim()),
                Integer.parseInt(txtQtyOnHand.getText().trim()),
                "Other",
                txtBrand.getText(),
                LocalDate.now().toString(),
                "Active",
                txtBarcode.getText(),
                Double.parseDouble(txtUnitCost.getText().trim()),
                Double.parseDouble(txtWholesalePrice.getText().trim())
        );

        try {
            if (materialDetailBO.update(dto)) {
                new Alert(Alert.AlertType.INFORMATION, "Updated!").show();
                loadAllOther();
                clearFields();
                loadNextId();
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    @FXML
    void btnDeleteOnAction(ActionEvent event) {
        String code = lblId.getText();
        if (code.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select to delete!").show();
            return;
        }

        Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete this Other Part?", ButtonType.OK, ButtonType.CANCEL);
        if (c.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                if (materialDetailBO.delete(code)) {
                    new Alert(Alert.AlertType.INFORMATION, "Deleted!").show();
                    loadAllOther();
                    clearFields();
                    loadNextId();
                }
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
            }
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

    @FXML
    void btnClearOnAction(ActionEvent event) {
        clearFields();
    }
    @FXML
    void txtDescriptionOnKeyReleased(KeyEvent event) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllOther();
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

    private void clearFields() {
        txtDescription.clear();
        txtQtyOnHand.clear();
        txtUnitPrice.clear();
        txtBrand.clear();
        cmbSupId.setValue(null);
        loadNextId();
        txtUnitCost.clear();
        txtWholesalePrice.clear();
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
                        "Existing Other Part loaded").show();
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
                "New Other Item — enter details & Save").show();
    }

    private void loadSuppliers() {
        try {
            List<SupplierDTO> list = materialBO.getAllSuppliers();
            ObservableList<SupplierDTO> ob = FXCollections.observableArrayList(list);

            cmbSupId.setItems(ob);
            cmbSupId.setCellFactory(param -> new ListCell<>() {
                @Override
                protected void updateItem(SupplierDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName());
                }
            });

            cmbSupId.setButtonCell(new ListCell<>() {
                @Override
                protected void updateItem(SupplierDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getName());
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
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

    private boolean isValid() {
        return Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtUnitPrice)
                && Regex.setTextColor(lk.ijse.AutoCareCenter.Util.TextField.UNITPRICE, txtQtyOnHand);
    }

    @FXML
    void btnSearchOnAction(ActionEvent event) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllOther();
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
            new Alert(Alert.AlertType.INFORMATION, "No results found!").show();
        }
    }

    @FXML
    void btnResetOnAction(ActionEvent event) {
        txtSearchDescription.clear();
        loadAllOther();
    }

    @FXML
    void btnBackOnAction(ActionEvent actionEvent) throws IOException {
        if (keyHandler != null && lblId.getScene() != null) {
            lblId.getScene().removeEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        }
        setUi("oils_form.fxml");
    }

    private void setUi(String fileName) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/view/" + fileName));
        Pane newRoot = fxmlLoader.load();
        AnchorPane.setTopAnchor(newRoot, 0.0);
        AnchorPane.setBottomAnchor(newRoot, 0.0);
        AnchorPane.setLeftAnchor(newRoot, 0.0);
        AnchorPane.setRightAnchor(newRoot, 0.0);
        root.getChildren().clear();
        root.getChildren().setAll(newRoot);
    }

    public void onClose() {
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
