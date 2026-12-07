package lk.ijse.AutoCareCenter.controller;

import javafx.animation.PauseTransition;
import javafx.stage.Stage;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.stage.Window;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.util.Duration;
import javafx.util.StringConverter;
import lk.ijse.AutoCareCenter.Util.Regex;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.*;
import lk.ijse.AutoCareCenter.db.DbConnection;
import lk.ijse.AutoCareCenter.entity.ChequePayment;
import lk.ijse.AutoCareCenter.entity.Customer;
import lk.ijse.AutoCareCenter.entity.MaterialDetails;
import lk.ijse.AutoCareCenter.model.*;
import lk.ijse.AutoCareCenter.model.tm.OrdersTm;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.view.JasperViewer;


import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class OrdersFormController {
    @FXML
    private TableColumn<?, ?> colCharge;

    @FXML
    private ComboBox<String> cmbMaterialDesc;

    @FXML
    private ComboBox<String> cmbPriceType;

    @FXML
    private TextField txtAgentName;

    @FXML
    private TextField txtCommissionRate;

    @FXML
    private ComboBox<String> cmbUnit;

    @FXML
    private TextField txtServiceCharge;

    @FXML
    private Button btnPlaceOrder;

    @FXML
    private Button btnChequeClose;

    @FXML
    private TextField txtPaidAmount;

    @FXML
    private TextField txtDiscount;

    @FXML
    private Label lblDiscountAmount;

    @FXML
    private Label lblBalance;

    @FXML
    private TextField txtCustomerName;

    @FXML
    private TextField txtCustomerPhone;

    @FXML
    private ComboBox<String> cmbMaterialCode;

    @FXML
    private TextField txtBranch;

    @FXML
    private ComboBox<Customer> cmbCustomer;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtAddress;

    @FXML
    private TextField txtChequeDate;

    @FXML
    private TextField txtChequeNo;

    @FXML
    private TableColumn<?, ?> colAction;

    @FXML
    private TableColumn<?, ?> colDescription;

    @FXML
    private TableColumn<?, ?> colItemCode;

    @FXML
    private TableColumn<OrdersTm, Integer> colQty;

    @FXML
    private TableColumn<?, ?> colTotal;

    @FXML
    private TableColumn<?, ?> colUnitPrice;

    @FXML
    private Label LblCustomerName;
    @FXML
    private Label lblOrderId;

    @FXML
    private Label lblDescription;

    @FXML
    private Label lblNetTotal;

    @FXML
    private Label lblOrderDate;

    @FXML
    private AnchorPane chequePane;

    @FXML
    private ComboBox<String> cmbPaymentMethod;

    @FXML
    private Label lblQtyOnHand;

    @FXML
    private Label lblUnitPrice;

    @FXML
    private TextField txtBank;

    @FXML
    private AnchorPane root;

    @FXML
    private TableView<OrdersTm> tblOrderCart;

    @FXML
    private TextField txtQty;
    private ObservableList<OrdersTm> ordersList = FXCollections.observableArrayList();
    private double netTotal = 0;
    private String currentOrderId;
    PurchaseOrderBO purchaseOrderBO = (PurchaseOrderBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.PO);
    ChequeBO chequeBO = (ChequeBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.CHEQUE);
    AgentCommissionBO commissionBO =
            (AgentCommissionBO) BOFactory.getBoFactory()
                    .getBO(BOFactory.BOTypes.AGENTCOMMISSION);
    private final CustomerBO customerBO = (CustomerBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.CUSTOMER);
    private final LoanBO loanBO = (LoanBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.LOAN);


    double serviceCharge = 0.0;
    double discountAmount = 0;
    private double retailPrice = 0;
    private double wholesalePrice = 0;

    private Map<String, MaterialDetailsDTO> materialMap = new HashMap<>();
    private boolean materialSelectionInProgress = false;

    @FXML
    private TextField txtBarcode;

    private Scene materialPopupScene;

    MaterialDetailBO materialDetailBO =
            (MaterialDetailBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.MATERIALDETAILS);
    private List<Customer> customerList = new ArrayList<>();
    private final ObservableList<String> allMaterialDescriptions = FXCollections.observableArrayList();
    private boolean isUpdatingMaterialDesc = false;

    public void initialize() {
        setCellValueFactory();
        loadNextOrderId();
        setDate();
        getMaterialsIds();
        loadMaterialDescriptions();
        cmbMaterialDesc.setEditable(true);
        loadCustomers();
        setupCustomerComboBox();
        cmbCustomer.setOnAction(e -> setCustomerData());


        // ------------------ Add row click listener ------------------

        Platform.runLater(() -> {

            TextField editor = cmbMaterialDesc.getEditor();

            setupArrowNavigation(txtQty, txtServiceCharge, cmbMaterialDesc);
            setupArrowNavigation(txtServiceCharge, txtPaidAmount, txtQty);
            setupArrowNavigation(txtPaidAmount, btnPlaceOrder, txtServiceCharge);

            txtBarcode.requestFocus();
        });
        cmbPaymentMethod.getItems().addAll(
                "CASH",
                "CHEQUE",
                "CARD"
        );

        chequePane.setVisible(false);

        txtBarcode.setOnAction(e -> {
            System.out.println("txtBarcode");
            handleBarcodeScan();
        });

        Platform.runLater(() -> txtBarcode.requestFocus());
        txtServiceCharge.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.matches("\\d*(\\.\\d*)?")) {
                calculateNetTotal();
            }
        });

//        txtQty.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
//            if (event.getCode() == KeyCode.ENTER) {
//                btnPlaceCartOnAction(new ActionEvent());
//                txtBarcode.requestFocus();
//                event.consume();
//            }
//        });


//        tblOrderCart.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
//
//            if (event.getCode() == KeyCode.DELETE) {
//                OrdersTm selected = tblOrderCart.getSelectionModel().getSelectedItem();
//                if (selected != null) {
//                    ordersList.remove(selected);
//                    calculateNetTotal();
//                }
//            }
//
//            if (event.getCode() == KeyCode.ESCAPE) {
//                txtBarcode.requestFocus();
//            }
//        });
//        txtQty.setOnKeyPressed(event -> {
//            if (event.getCode() == KeyCode.ENTER) {
//                btnPlaceCartOnAction(new ActionEvent());
//                txtBarcode.requestFocus();
//            }
//        });


        cmbUnit.setItems(FXCollections.observableArrayList("ML", "L"));
        cmbUnit.setValue("ML"); // default

        cmbUnit.setDisable(true); // default disable
        cmbMaterialDesc.setEditable(true);

        txtQty.setOnAction(event -> {
            try {
                btnPlaceCartOnAction(new ActionEvent());
            } catch (SQLException e) {
                throw new RuntimeException(e);
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
            txtBarcode.requestFocus(); // next scan ready
        });
        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {

            switch (e.getCode()) {

//                case ENTER:
//                    try {
//                        btnPlaceCartOnAction(new ActionEvent());
//                    } catch (Exception ex) {
//                        throw new RuntimeException(ex);
//                    }
//                    break;

                case ESCAPE:
                    clearForm();
                    break;

                case F2:
                    cmbPaymentMethod.setValue("CASH");
                    break;

                case F3:
                    cmbPaymentMethod.setValue("CHEQUE");
                    break;
                case F4:
                    try {
                        btnPlaceOrderOnAction(new ActionEvent());
                    } catch (Exception ex) {
                        throw new RuntimeException(ex);
                    }
                    break;
                case DELETE:
                    OrdersTm selected = tblOrderCart.getSelectionModel().getSelectedItem();
                    if (selected != null) {
                        ordersList.remove(selected);
                        calculateNetTotal();
                    }
                    break;
            }
        });

        txtDiscount.textProperty().addListener((obs, oldVal, newVal) -> {

            if (newVal == null || newVal.isEmpty()) {
                calculateNetTotal();
                return;
            }

            if (!newVal.matches("\\d*(\\.\\d*)?")) {
                txtDiscount.setText(oldVal);
                return;
            }

            try {
                double discountPercent = Double.parseDouble(newVal);

                if (!Double.isFinite(discountPercent)
                        || discountPercent < 0
                        || discountPercent > 100) {

                    txtDiscount.setText(oldVal);
                    return;
                }

                calculateNetTotal();

            } catch (NumberFormatException e) {
                txtDiscount.setText(oldVal);
            }
        });
        cmbPriceType.setItems(FXCollections.observableArrayList(
                "RETAIL",
                "WHOLESALE"
        ));

        cmbPriceType.setValue("RETAIL"); // default

        cmbCustomer.setOnAction(e -> {

            Customer selected = cmbCustomer.getValue();

            if (selected != null) {

                txtPhone.setText(selected.getPhone());
                txtAddress.setText(selected.getAddress());

            } else {

                txtPhone.clear();
                txtAddress.clear();

            }

        });
    }


    private void setCellValueFactory() {
        colItemCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colQty.setCellFactory(column -> new TableCell<OrdersTm, Integer>() {

            @Override
            protected void updateItem(Integer qty, boolean empty) {
                super.updateItem(qty, empty);

                if (empty || qty == null) {
                    setText(null);
                    return;
                }

                OrdersTm order = getTableRow().getItem();

                if (order != null
                        && order.getCode() != null
                        && order.getCode().toUpperCase().startsWith("OIL")) {

                    if (qty >= 1000) {
                        double liters = qty / 1000.0;

                        setText(String.format(
                                        java.util.Locale.US,
                                        "%.3f",
                                        liters
                                ).replaceAll("0+$", "")
                                .replaceAll("\\.$", "") + " L");

                    } else {
                        setText(qty + " ML");
                    }

                } else {
                    setText(String.valueOf(qty));
                }
            }
        });
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colAction.setCellValueFactory(new PropertyValueFactory<>("btnRemove"));


    }

    private void loadNextOrderId() {
        try {
            String currentId = purchaseOrderBO.currentId();
            System.out.println("currentId = " + currentId);
            String nextId = nextId(currentId);
            System.out.println("nextId = " + nextId);

            lblOrderId.setText(nextId);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
    private void setCustomerData() {
        Customer customer = cmbCustomer.getValue();
        if (customer != null) {
            txtPhone.setText(customer.getPhone());
            txtAddress.setText(customer.getAddress()); // <-- set address too
        } else {
            txtPhone.clear();
            txtAddress.clear();
        }
    }
    public void openCustomerForm() throws IOException {

        Stage stage = new Stage();
        stage.setScene(new Scene(
                FXMLLoader.load(getClass().getResource("/view/customer.fxml"))
        ));
        stage.showAndWait();

        loadCustomers();
    }
    private void loadCustomers() {
        try {
            // 1️⃣ Load all customers from BO
            List<CustomerDTO> customerDTOs = customerBO.loadAll();

            // 2️⃣ Convert DTO → Customer objects
            customerList = customerDTOs.stream()
                    .map(dto -> new Customer(dto.getId(), dto.getName(), dto.getPhone(), dto.getAddress()))
                    .collect(Collectors.toList());

            // 3️⃣ Clear and add all to ComboBox
            cmbCustomer.getItems().clear();
            cmbCustomer.getItems().addAll(customerList);

            // 4️⃣ Show name in ComboBox list
            cmbCustomer.setCellFactory(param -> new ListCell<>() {
                @Override
                protected void updateItem(Customer c, boolean empty) {
                    super.updateItem(c, empty);
                    setText(empty || c == null ? "" : c.getName());
                }
            });

            // 5️⃣ Show name in selected button cell
            cmbCustomer.setButtonCell(new ListCell<>() {
                @Override
                protected void updateItem(Customer c, boolean empty) {
                    super.updateItem(c, empty);
                    setText(empty || c == null ? "" : c.getName());
                }
            });

            // 6️⃣ When customer selected, set phone & address
            cmbCustomer.setOnAction(e -> {
                Customer customer = cmbCustomer.getValue();
                if (customer != null) {
                    txtPhone.setText(customer.getPhone());
                    txtAddress.setText(customer.getAddress());
                } else {
                    txtPhone.clear();
                    txtAddress.clear();
                }
            });

            setupCustomerComboBox(); // 🔑 Auto-complete setup

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to load customers!").show();
        }
    }
    private void setupCustomerComboBox() {
        cmbCustomer.setEditable(true);

        ObservableList<Customer> originalList = FXCollections.observableArrayList(customerList);
        cmbCustomer.setItems(originalList);

        cmbCustomer.setConverter(new StringConverter<Customer>() {
            @Override
            public String toString(Customer customer) {
                return customer == null ? "" : customer.getName();
            }

            @Override
            public Customer fromString(String string) {
                for (Customer c : customerList) {
                    if (c.getName().equalsIgnoreCase(string)) {
                        return c;
                    }
                }
                return null; // new customer not found
            }
        });

        cmbCustomer.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? "" : c.getName());
            }
        });

        cmbCustomer.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? "" : c.getName());
            }
        });

        // Text property listener for search
        cmbCustomer.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.isEmpty()) {
                cmbCustomer.setItems(originalList);
            } else {
                ObservableList<Customer> filtered = FXCollections.observableArrayList();
                for (Customer c : originalList) {
                    if (c.getName().toLowerCase().contains(newText.toLowerCase())) {
                        filtered.add(c);
                    }
                }
                cmbCustomer.setItems(filtered);
            }
            cmbCustomer.show();
        });

        // Safe selection handling
        cmbCustomer.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                // Ensure newValue is a Customer
                Customer selected = (newValue instanceof Customer) ? (Customer) newValue : null;
                if (selected != null) {
                    txtPhone.setText(selected.getPhone());
                    txtAddress.setText(selected.getAddress());
                } else {
                    txtPhone.clear();
                    txtAddress.clear();
                }
            } else {
                txtPhone.clear();
                txtAddress.clear();
            }
        });
    }


    private String nextId(String currentId) {
        if (currentId != null) {
            int id = Integer.parseInt(currentId.replace("O", ""));
            id++;
            return "O" + id;
        }
        return "O1";
    }

    @FXML
    void btnPlaceCartOnAction(ActionEvent event) throws SQLException, ClassNotFoundException {

        String code = cmbMaterialCode.getValue();
        String description = lblDescription.getText();
        String qtyText = txtQty.getText();
        String unitPriceText = lblUnitPrice.getText();
        //   int qtyOnHand = Integer.parseInt(lblQtyOnHand.getText());
        double inputQty = Double.parseDouble(qtyText);
        MaterialDetailsDTO selectedMaterial = materialDetailBO.loadAll()
                .stream()
                .filter(m -> m.getCode().equals(code))
                .findFirst()
                .orElse(null);

        if (selectedMaterial == null) {
            new Alert(Alert.AlertType.WARNING, "Material not found!").show();
            return;
        }

        double qtyOnHand = selectedMaterial.getQtyOnHand();

        String unit = cmbUnit.isDisabled() ? "PCS" : cmbUnit.getValue();

        double finalQty = convertToBaseUnit(inputQty, unit);

        boolean isOil = !cmbUnit.isDisabled();

        if (finalQty > qtyOnHand) {
            new Alert(Alert.AlertType.WARNING,
                    "Quantity exceeds available stock!").show();
            txtQty.clear();
            return;
        }

        if (code == null || code.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select an item first!").show();
            cmbMaterialCode.requestFocus();
            return;
        }
        if (description == null || description.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Description is missing!").show();
            cmbMaterialCode.requestFocus();
            return;
        }
        if (qtyText == null || qtyText.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Enter quantity!").show();
            txtQty.requestFocus();
            return;
        }
        if (!qtyText.matches("\\d*(\\.\\d+)?")) {
            new Alert(Alert.AlertType.WARNING, "Quantity must be numeric!").show();
            txtQty.requestFocus();
            return;
        }

        if (unitPriceText == null || unitPriceText.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Unit price is missing!").show();
            cmbMaterialCode.requestFocus();
            return;
        }

        double unitPrice = Double.parseDouble(unitPriceText);

        if (qtyOnHand <= 0) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Item is out of stock!"
            ).show();

            txtQty.clear();
            return;
        }

        if (finalQty > qtyOnHand) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Quantity exceeds available stock!"
            ).show();

            txtQty.clear();
            return;
        }
        double total = calculateItemTotal(
                finalQty,
                unitPrice,
                isOil
        );

        //double total = qty * unitPrice;

        Button btnRemove = new Button("remove");
        btnRemove.setCursor(Cursor.HAND);

        btnRemove.setOnAction(e -> {
            ButtonType yes = new ButtonType("Yes", ButtonBar.ButtonData.OK_DONE);
            ButtonType no = new ButtonType("No", ButtonBar.ButtonData.CANCEL_CLOSE);

            Optional<ButtonType> result = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Are you sure to remove?",
                    yes, no
            ).showAndWait();

            if (result.orElse(no) == yes) {
                OrdersTm tm = tblOrderCart.getItems()
                        .stream()
                        .filter(item -> item.getBtnRemove() == btnRemove)
                        .findFirst()
                        .orElse(null);

                if (tm != null) {
                    ordersList.remove(tm);
                    tblOrderCart.refresh();
                    calculateNetTotal();
                }
            }
        });

        Optional<OrdersTm> existing = ordersList.stream()
                .filter(item -> item.getCode().equals(code))
                .findFirst();

        if (existing.isPresent()) {

            OrdersTm tm = existing.get();
            double newQty = tm.getQty() + finalQty;

            if (newQty > qtyOnHand) {
                new Alert(Alert.AlertType.WARNING,
                        "Cannot add more than available stock!").show();
                return;
            }

            tm.setQty((int) newQty);

            tm.setTotal(
                    calculateItemTotal(
                            newQty,
                            unitPrice,
                            isOil
                    )
            );
            tblOrderCart.refresh();
            calculateNetTotal();
            txtQty.clear();
            return;
        }


        OrdersTm ordersTm = new OrdersTm(
                code,
                description + " (" + inputQty + " " + unit + ")",
                (int) finalQty,
                unitPrice,
                total,
                btnRemove
        );

        ordersList.add(ordersTm);
        tblOrderCart.setItems(ordersList);
        txtQty.setText("");
        calculateNetTotal();
    }

    private double calculateItemTotal(
            double baseQty,
            double unitPrice,
            boolean oil
    ) {

        if (oil) {
            // baseQty is stored in ML
            // Oil price is per Liter
            return (baseQty / 1000.0) * unitPrice;
        }

        // Other products: PCS × price
        return baseQty * unitPrice;
    }



    private void calculateNetTotal() {

        netTotal = 0;

        for (OrdersTm item : tblOrderCart.getItems()) {
            netTotal += item.getTotal();
        }

        // Service Charge
        serviceCharge = 0;

        try {
            if (!txtServiceCharge.getText().trim().isEmpty()) {
                serviceCharge = Double.parseDouble(
                        txtServiceCharge.getText().trim()
                );
            }
        } catch (NumberFormatException e) {
            serviceCharge = 0;
        }

        double totalBeforeDiscount = netTotal + serviceCharge;

        // Discount Percentage
        double discountPercent = 0;

        try {
            if (!txtDiscount.getText().trim().isEmpty()) {
                discountPercent = Double.parseDouble(
                        txtDiscount.getText().trim()
                );
            }
        } catch (NumberFormatException e) {
            discountPercent = 0;
        }

        // Limit 0% - 100%
        discountPercent = Math.max(0, Math.min(100, discountPercent));

        // Calculate Discount Amount
        discountAmount = totalBeforeDiscount * discountPercent / 100.0;

        double finalTotal = totalBeforeDiscount - discountAmount;

        lblDiscountAmount.setText(
                String.format(java.util.Locale.US, "%.2f", discountAmount)
        );

        lblNetTotal.setText(
                String.format(java.util.Locale.US, "%.2f", finalTotal)
        );
    }


    @FXML
    void btnPlaceOrderOnAction(ActionEvent event) throws Exception {

        // ================================
        // 1. CHECK CART
        // ================================
        if (tblOrderCart.getItems().isEmpty()) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Cart is empty! Please add items before placing an order."
            ).show();
            return;
        }

        // ================================
        // 2. CHECK PAYMENT METHOD
        // ================================
        if (cmbPaymentMethod.getValue() == null) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Select payment method!"
            ).show();
            return;
        }

        // ================================
        // 3. ORDER DETAILS
        // ================================
        String orderId = lblOrderId.getText();
        Date date = Date.valueOf(LocalDate.now());

        // ================================
        // 4. GET SERVICE CHARGE
        // ================================
        serviceCharge = 0.0;

        if (txtServiceCharge.getText() != null &&
                !txtServiceCharge.getText().trim().isEmpty()) {

            try {
                serviceCharge =
                        Double.parseDouble(txtServiceCharge.getText().trim());

                if (serviceCharge < 0) {
                    new Alert(
                            Alert.AlertType.WARNING,
                            "Service charge cannot be negative!"
                    ).show();

                    txtServiceCharge.requestFocus();
                    return;
                }

            } catch (NumberFormatException e) {

                new Alert(
                        Alert.AlertType.WARNING,
                        "Invalid service charge value!"
                ).show();

                txtServiceCharge.requestFocus();
                return;
            }
        }

        // ================================
        // 5. GET DISCOUNT
        // ================================
        // 5. GET DISCOUNT PERCENTAGE

        double discountPercent = 0.0;

        try {
            String discountText = txtDiscount.getText();

            if (discountText != null && !discountText.trim().isEmpty()) {
                discountPercent = Double.parseDouble(discountText.trim());
            }

            if (!Double.isFinite(discountPercent)
                    || discountPercent < 0
                    || discountPercent > 100) {

                new Alert(
                        Alert.AlertType.WARNING,
                        "Discount must be between 0% and 100%!"
                ).show();

                txtDiscount.requestFocus();
                return;
            }

        } catch (NumberFormatException e) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Invalid discount percentage!"
            ).show();
            return;
        }

// Calculate actual discount amount
        double totalBeforeDiscount = netTotal + serviceCharge;

        discountAmount = totalBeforeDiscount * discountPercent / 100.0;

        // ================================
        // 6. PAYMENT METHOD
        // ================================
        String method = cmbPaymentMethod.getValue();

        String paymentId;

        try {

            // ================================
            // 7. CREATE ORDER DETAILS
            // ================================
            List<OrderDetailsDTO> orderDetails = new ArrayList<>();

            for (int i = 0; i < tblOrderCart.getItems().size(); i++) {

                OrdersTm tm = tblOrderCart.getItems().get(i);

                /*
                 * IMPORTANT:
                 *
                 * Service Charge සහ Discount කියන්නේ
                 * මුළු ORDER එකට අදාල values.
                 *
                 * ඒ නිසා හැම item row එකටම save කරන්න එපා.
                 *
                 * First row එකට විතරක් save කරනවා.
                 */

                double rowServiceCharge = 0.0;
                double rowDiscount = 0.0;

                if (i == 0) {
                    rowServiceCharge = serviceCharge;
                    rowDiscount = discountAmount;
                }

                OrderDetailsDTO dto = new OrderDetailsDTO(
                        orderId,
                        tm.getCode(),
                        tm.getQty(),
                        tm.getUnitPrice(),

                        // Only first item
                        rowServiceCharge,

                        tm.getTotal(),

                        // Only first item
                        rowDiscount
                );

                orderDetails.add(dto);
            }

            // ================================
            // 8. SAVE ORDER
            // ================================
            paymentId = saveOrder(
                    orderId,
                    date,
                    method,
                    orderDetails
            );

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Order failed!"
            ).show();

            return;
        }

        // ================================
        // 9. ORDER SAVED SUCCESSFULLY
        // ================================
        if (paymentId != null) {

            // ================================
            // 10. SAVE AGENT COMMISSION
            // ================================
            if (txtAgentName.getText() != null &&
                    !txtAgentName.getText().trim().isEmpty()) {

                saveAgentCommissionIfNeeded(
                        orderId,
                        Double.parseDouble(lblNetTotal.getText())
                );
            }

            // ================================
            // 11. SAVE CHEQUE
            // ================================
            if ("CHEQUE".equals(cmbPaymentMethod.getValue())) {
                saveChequePayment(paymentId);
            }

            // ================================
            // 12. PRINT BILL
            // ================================
            Optional<ButtonType> result = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Print bill now?",
                    ButtonType.YES,
                    ButtonType.NO
            ).showAndWait();

            if (result.orElse(ButtonType.NO) == ButtonType.YES) {
                printBill();
            }

            // ================================
            // 13. SUCCESS MESSAGE
            // ================================
            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Order placed successfully!"
            ).show();

            // ================================
            // 14. NEXT ORDER ID
            // ================================
            loadNextOrderId();

            // ================================
            // 15. REFRESH PAGE
            // ================================
            PauseTransition pause =
                    new PauseTransition(Duration.seconds(1.5));

            pause.setOnFinished(e -> refreshPage());

            pause.play();

        } else {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Order not placed!"
            ).show();
        }
    }

    public String saveOrder(String orderId, Date date,String paymentMethod, List<OrderDetailsDTO> orderDetails) throws SQLException, ClassNotFoundException {
        OrdersDTO orderDTO = new OrdersDTO(orderId, date, orderDetails,paymentMethod);
        return purchaseOrderBO.saveOrder(orderDTO);
    }

    @FXML
    void cmbmaterialOnAction(ActionEvent event) {

        String code = cmbMaterialCode.getValue();

        try {
            MaterialDetails materials = purchaseOrderBO.searchByMaterialId(code);

            if (materials != null) {


                retailPrice = materials.getUnitPrice();
                wholesalePrice = materials.getWholesalePrice();

                MaterialDetailsDTO dto = new MaterialDetailsDTO(
                        materials.getCode(),
                        materials.getSupId(),
                        materials.getDescription(),
                        materials.getCategory(),
                        materials.getBrand(),
                        materials.getUnitPrice(),
                        materials.getUnitCost(),
                        materials.getWholesalePrice(),
                        materials.getQtyOnHand(),
                        materials.getBarcode()
                );


                applyMaterialToUI(dto);


                if ("OIL".equalsIgnoreCase(materials.getCategory())) {
                    cmbUnit.setDisable(false);
                } else {
                    cmbUnit.setDisable(true);
                    cmbUnit.setValue("PCS");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        txtQty.requestFocus();
    }


    @FXML
    void txtQtyOnAction(ActionEvent event) throws SQLException, ClassNotFoundException {
        btnPlaceCartOnAction(event);

    }

    private void setDate() {
        LocalDate now = LocalDate.now();
        lblOrderDate.setText(String.valueOf(now));
    }

    public void getMaterialsIds() {

        ObservableList<String> obList = FXCollections.observableArrayList();

        try {
            List<String> idList = purchaseOrderBO.getCodes();

            for (String id : idList) {
                obList.add(id);
            }
            cmbMaterialCode.setItems(obList);


        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
    @FXML
    public void btnPrintBillOnAction(ActionEvent actionEvent) {
        printBill();
    }
    private void printBill() {
        try {
            // 1. Load Jasper Report
            JasperReport jasperReport =
                    lk.ijse.AutoCareCenter.Util.ReportUtil
                            .getCompiledReport("/Reports/newOne.jrxml");

            // 2. Customer
            Customer customer = cmbCustomer.getValue();

            String customerName =
                    (customer != null)
                            ? customer.getName()
                            : "Guest Customer";

            // 3. Loan balance
            double loanBalance = 0.0;

            if (customer != null) {
                try {
                    loanBalance = loanBO.getRemainingLoan(
                            customer.getName(),
                            customer.getPhone()
                    );
                } catch (Exception e) {
                    loanBalance = 0.0;
                }
            }

            // 4. Service Charge
            double billServiceCharge = 0.0;

            if (txtServiceCharge.getText() != null &&
                    !txtServiceCharge.getText().trim().isEmpty()) {

                billServiceCharge =
                        Double.parseDouble(txtServiceCharge.getText().trim());
            }

            // 5. Discount
            double billDiscount = discountAmount;

            // 6. Jasper Parameters
            Map<String, Object> data = new HashMap<>();

            data.put("orderId", lblOrderId.getText());

            data.put(
                    "Name",
                    customerName
            );

            data.put(
                    "nettotal",
                    String.format("%.2f",
                            Double.parseDouble(lblNetTotal.getText()))
            );

            data.put(
                    "ServiceCharge",
                    String.format("%.2f", billServiceCharge)
            );

            data.put(
                    "Discount",
                    String.format("%.2f", billDiscount)
            );

            data.put(
                    "loanBalance",
                    loanBalance
            );

            // 7. Fill Report
            JasperPrint jasperPrint =
                    JasperFillManager.fillReport(
                            jasperReport,
                            data,
                            DbConnection.getInstance().getConnection()
                    );

            // 8. Create Bill Folder
            String userHome = System.getProperty("user.home");

            File billDir = new File(
                    userHome
                            + File.separator
                            + "Documents"
                            + File.separator
                            + "OilMart_Bills"
            );

            if (!billDir.exists()) {
                billDir.mkdirs();
            }

            // 9. PDF File Name
            String filePath =
                    billDir.getAbsolutePath()
                            + File.separator
                            + "Bill_"
                            + lblOrderId.getText()
                            + "_"
                            + System.currentTimeMillis()
                            + ".pdf";

            // 10. Save PDF
            JasperExportManager.exportReportToPdfFile(
                    jasperPrint,
                    filePath
            );

            System.out.println(
                    "PDF saved: " + filePath
            );

            // 11. Direct Print
            JasperPrintManager.printReport(
                    jasperPrint,
                    false
            );

            lk.ijse.AutoCareCenter.Util.CashDrawerUtil.openDrawer();


            System.out.println(
                    "Bill sent to printer successfully."
            );

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Bill print failed!\n" + e.getMessage()
            ).show();
        }
    }
    @FXML
    private void openLoanPayment() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/LoanPaymentForm.fxml"));
            Parent root = loader.load();

            LoanPaymentController controller = loader.getController();

            // General info
            controller.setOrderId(lblOrderId.getText());
            controller.setNetTotal(Double.parseDouble(lblNetTotal.getText()));
            double serviceCharge = txtServiceCharge.getText().isEmpty() ? 0.0 :
                    Double.parseDouble(txtServiceCharge.getText());
            controller.setServiceCharge(serviceCharge);

            controller.setUnitPrice(Double.parseDouble(lblUnitPrice.getText()));
            controller.setDescription(lblDescription.getText());

            // 1️⃣ Full cart
            controller.setOrdersList(new ArrayList<>(ordersList));

            // 2️⃣ Optionally: Only selected items
            // ObservableList<OrdersTm> selectedItems = tblOrderCart.getSelectionModel().getSelectedItems();
            // controller.setOrdersList(new ArrayList<>(selectedItems));

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void ServiceChargeOnAction(ActionEvent actionEvent) {
    }

//    private void handleBarcodeScan() {
//        String barcode = txtBarcode.getText().trim();
//        if (barcode.isEmpty()) return;
//
//        try {
//            MaterialDetailsDTO dto = materialDetailBO.findByBarcode(barcode);
//            if (dto == null) {
//                new Alert(Alert.AlertType.WARNING, "Item not found for barcode!").show();
//                txtBarcode.clear();
//                return;
//            }
//
//            double qtyOnHand = dto.getQtyOnHand();
//
//            // 🔹 Qty (default = 1)
//            double inputQty = 1;
//            if (txtQty.getText() != null && txtQty.getText().matches("\\d+")) {
//                inputQty = Double.parseDouble(txtQty.getText());
//            }
//
//            double finalQty = convertToBaseUnit(inputQty, "PCS");
//
//            if (finalQty > qtyOnHand) {
//                new Alert(Alert.AlertType.WARNING, "Quantity exceeds available stock!").show();
//                txtQty.clear();
//                return;
//            }
//
//
//            double selectedPrice =
//                    "WHOLESALE".equals(cmbPriceType.getValue())
//                            ? dto.getWholesalePrice()
//                            : dto.getUnitPrice();
//
//
//            // 🔹 Check cart
//            Optional<OrdersTm> existing = ordersList.stream()
//                    .filter(item -> item.getCode().equals(dto.getCode()))
//                    .findFirst();
//
//            if (existing.isPresent()) {
//                OrdersTm tm = existing.get();
//                double newQty = tm.getQty() + finalQty;
//
//                if (newQty > qtyOnHand) {
//                    new Alert(Alert.AlertType.WARNING, "Cannot add more than available stock!").show();
//                    return;
//                }
//
//                tm.setQty((int) newQty);
//                tm.setTotal(newQty * tm.getUnitPrice());
//                tblOrderCart.refresh();
//
//            } else {
//                Button btnRemove = new Button("remove");
//                btnRemove.setCursor(Cursor.HAND);
//                btnRemove.setOnAction(e -> {
//                    ordersList.removeIf(item -> item.getBtnRemove() == btnRemove);
//                    tblOrderCart.refresh();
//                    calculateNetTotal();
//                });
//
//                OrdersTm ordersTm = new OrdersTm(
//                        dto.getCode(),
//                        dto.getDescription(),
//                        (int) finalQty,
//                        selectedPrice,
//                        finalQty * selectedPrice,
//                        btnRemove
//                );
//
//                ordersList.add(ordersTm);
//                tblOrderCart.setItems(ordersList);
//            }
//
//            // 🔹 UI updates
//            applyMaterialToUI(dto);
//            //  lblQtyOnHand.setText(String.valueOf(dto.getQtyOnHand()));
//
//            calculateNetTotal();
//            txtQty.clear();
//            txtBarcode.clear();
//            txtBarcode.requestFocus();
//
//        } catch (Exception e) {
//            e.printStackTrace();
//            java.awt.Toolkit.getDefaultToolkit().beep();
//        }
//    }
private void handleBarcodeScan() {

    String barcode = txtBarcode.getText() == null
            ? ""
            : txtBarcode.getText().trim();

    if (barcode.isEmpty()) {
        return;
    }

    try {

        // ==========================================
        // 1. FIND MATERIAL USING BARCODE
        // ==========================================
        MaterialDetailsDTO dto =
                materialDetailBO.findByBarcode(barcode);

        if (dto == null) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Item not found for barcode!"
            ).show();

            txtBarcode.clear();
            txtBarcode.requestFocus();
            return;
        }

        // ==========================================
        // 2. CHECK PRODUCT TYPE
        // ==========================================
        boolean isOil =
                dto.getCategory() != null &&
                        dto.getCategory().equalsIgnoreCase("Oil");

        double qtyOnHand = dto.getQtyOnHand();

        if (qtyOnHand <= 0) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Item is out of stock!"
            ).show();

            txtQty.clear();
            txtBarcode.clear();
            txtBarcode.requestFocus();
            return;
        }

        // ==========================================
        // 3. GET QUANTITY
        // ==========================================
        double inputQty = 1.0;

        String qtyText = txtQty.getText();

        if (qtyText != null && !qtyText.trim().isEmpty()) {

            qtyText = qtyText.trim();

            if (!qtyText.matches("\\d+(\\.\\d+)?")) {

                new Alert(
                        Alert.AlertType.WARNING,
                        "Quantity must be numeric!"
                ).show();

                txtQty.clear();
                txtQty.requestFocus();
                return;
            }

            inputQty = Double.parseDouble(qtyText);
        }

        if (inputQty <= 0) {

            new Alert(
                    Alert.AlertType.WARNING,
                    "Quantity must be greater than 0!"
            ).show();

            txtQty.clear();
            txtQty.requestFocus();
            return;
        }

        // ==========================================
        // 4. DETERMINE UNIT
        // ==========================================
        String unit;

        if (isOil) {

            /*
             * Oil:
             * User can select ML or L.
             *
             * Example:
             * 500 ML -> 500 ML
             * 1 L    -> 1000 ML
             * 1.5 L  -> 1500 ML
             */

            if (cmbUnit.getValue() == null) {
                unit = "ML";
            } else {
                unit = cmbUnit.getValue();
            }

        } else {

            // Tyre / Battery / Spare Parts etc.
            unit = "PCS";
        }

        // ==========================================
        // 5. CONVERT TO DATABASE BASE UNIT
        // ==========================================
        double finalQty =
                convertToBaseUnit(inputQty, unit);

        /*
         * Oil:
         * finalQty = ML
         *
         * Other:
         * finalQty = PCS
         */

        // ==========================================
        // 6. STOCK CHECK
        // ==========================================
        if (finalQty > qtyOnHand) {

            String availableStock;

            if (isOil) {

                availableStock =
                        String.format(
                                "%.3f L",
                                qtyOnHand / 1000.0
                        );

            } else {

                availableStock =
                        String.format(
                                "%.0f PCS",
                                qtyOnHand
                        );
            }

            new Alert(
                    Alert.AlertType.WARNING,
                    "Quantity exceeds available stock!\n"
                            + "Available: "
                            + availableStock
            ).show();

            txtQty.clear();
            txtQty.requestFocus();
            return;
        }

        // ==========================================
        // 7. SELECT RETAIL / WHOLESALE PRICE
        // ==========================================
        double selectedPrice =
                "WHOLESALE".equalsIgnoreCase(
                        cmbPriceType.getValue()
                )
                        ? dto.getWholesalePrice()
                        : dto.getUnitPrice();

        // ==========================================
        // 8. CHECK WHETHER ITEM ALREADY IN CART
        // ==========================================
        Optional<OrdersTm> existing =
                ordersList.stream()
                        .filter(item ->
                                item.getCode().equals(dto.getCode())
                        )
                        .findFirst();

        if (existing.isPresent()) {

            OrdersTm tm = existing.get();

            double newQty =
                    tm.getQty() + finalQty;

            // --------------------------------------
            // CHECK TOTAL CART QTY AGAINST STOCK
            // --------------------------------------
            if (newQty > qtyOnHand) {

                String availableStock;

                if (isOil) {

                    availableStock =
                            String.format(
                                    "%.3f L",
                                    qtyOnHand / 1000.0
                            );

                } else {

                    availableStock =
                            String.format(
                                    "%.0f PCS",
                                    qtyOnHand
                            );
                }

                new Alert(
                        Alert.AlertType.WARNING,
                        "Cannot add more than available stock!\n"
                                + "Available: "
                                + availableStock
                ).show();

                txtQty.clear();
                return;
            }

            // Qty stored in BASE UNIT
            tm.setQty((int) Math.round(newQty));

            // --------------------------------------
            // CORRECT TOTAL CALCULATION
            // --------------------------------------
            tm.setTotal(
                    calculateItemTotal(
                            newQty,
                            selectedPrice,
                            isOil
                    )
            );

            tblOrderCart.refresh();

        } else {

            // ======================================
            // 9. CREATE REMOVE BUTTON
            // ======================================
            Button btnRemove =
                    new Button("remove");

            btnRemove.setCursor(Cursor.HAND);

            btnRemove.setOnAction(e -> {

                ButtonType yes =
                        new ButtonType(
                                "Yes",
                                ButtonBar.ButtonData.OK_DONE
                        );

                ButtonType no =
                        new ButtonType(
                                "No",
                                ButtonBar.ButtonData.CANCEL_CLOSE
                        );

                Optional<ButtonType> result =
                        new Alert(
                                Alert.AlertType.CONFIRMATION,
                                "Are you sure to remove?",
                                yes,
                                no
                        ).showAndWait();

                if (result.orElse(no) == yes) {

                    ordersList.removeIf(
                            item ->
                                    item.getBtnRemove()
                                            == btnRemove
                    );

                    tblOrderCart.refresh();
                    calculateNetTotal();
                }
            });

            // ======================================
            // 10. DESCRIPTION
            // ======================================
            String displayDescription;

            if (isOil) {

                displayDescription =
                        dto.getDescription()
                                + " ("
                                + inputQty
                                + " "
                                + unit
                                + ")";

            } else {

                displayDescription =
                        dto.getDescription();
            }

            // ======================================
            // 11. CALCULATE TOTAL
            // ======================================
            double total =
                    calculateItemTotal(
                            finalQty,
                            selectedPrice,
                            isOil
                    );

            // ======================================
            // 12. ADD TO CART
            // ======================================
            OrdersTm ordersTm =
                    new OrdersTm(
                            dto.getCode(),
                            displayDescription,
                            (int) Math.round(finalQty),
                            selectedPrice,
                            total,
                            btnRemove
                    );

            ordersList.add(ordersTm);

            tblOrderCart.setItems(ordersList);
        }

        // ==========================================
        // 13. UPDATE UI
        // ==========================================
        applyMaterialToUI(dto);

        calculateNetTotal();

        // ==========================================
        // 14. CLEAR FOR NEXT BARCODE
        // ==========================================
        txtQty.clear();
        txtBarcode.clear();

        txtBarcode.requestFocus();

    } catch (NumberFormatException e) {

        new Alert(
                Alert.AlertType.ERROR,
                "Invalid quantity or price!"
        ).show();

        txtQty.clear();

    } catch (Exception e) {

        e.printStackTrace();

        java.awt.Toolkit
                .getDefaultToolkit()
                .beep();

        new Alert(
                Alert.AlertType.ERROR,
                "Barcode processing failed!\n"
                        + e.getMessage()
        ).show();

        txtBarcode.clear();
        txtBarcode.requestFocus();
    }
}

    public void txtBarcodeOnAction(ActionEvent actionEvent) {
        //handleBarcodeScan();
    }

    private void saveChequePayment(String paymentId) throws Exception {

        String chequeId = "C" + System.nanoTime();

        ChequePayment chequePayment = new ChequePayment(
                chequeId,
                paymentId,
                txtCustomerName.getText(),
                txtCustomerPhone.getText(),
                txtChequeNo.getText(),
                txtBank.getText(),
                txtBranch.getText(),
                txtChequeDate.getText(),
                Double.parseDouble(lblNetTotal.getText()),
                "PENDING"
        );

        boolean saved = chequeBO.saveCheque(chequePayment);

        if (saved) {
            new Alert(Alert.AlertType.INFORMATION, "Cheque saved").show();
        } else {
            new Alert(Alert.AlertType.ERROR, "Cheque failed").show();
        }
    }

    @FXML
    private void btnChequeCloseOnAction(ActionEvent event) {
        // Hide the cheque pane
        chequePane.setVisible(false);

        // Clear all fields
        txtChequeNo.clear();
        txtBank.clear();
        txtBranch.clear();
        txtChequeDate.clear();
        txtCustomerName.clear();
        txtCustomerPhone.clear();
    }

    @FXML
    void txtPaidAmountOnKeyReleased(KeyEvent event) {

        try {
            double netTotal = Double.parseDouble(lblNetTotal.getText());
            double paidAmount = Double.parseDouble(txtPaidAmount.getText());

            double balance = paidAmount - netTotal;

            if (balance < 0) {
                lblBalance.setText("0.00");
                lblBalance.setTextFill(javafx.scene.paint.Color.RED);
            } else {
                lblBalance.setText(String.format("%.2f", balance));
                lblBalance.setTextFill(javafx.scene.paint.Color.web("#27ae60"));
            }

        } catch (NumberFormatException e) {
            lblBalance.setText("0.00");
        }
    }

    @FXML
    void cmbPaymentMethodOnAction(ActionEvent event) {

        String method = cmbPaymentMethod.getValue();

        if ("CHEQUE".equals(method)) {
            chequePane.setVisible(true);
            txtPaidAmount.setDisable(true); // cheque → exact amount
            lblBalance.setText("0.00");
        } else {
            chequePane.setVisible(false);
            txtPaidAmount.setDisable(false); // cash → balance needed
        }
    }

    private void clearForm() {

        // 🧹 Clear table
        ordersList.clear();
        tblOrderCart.refresh();

        // 🧹 Clear totals
        netTotal = 0;
        serviceCharge = 0.0;
        lblNetTotal.setText("0.00");
        lblBalance.setText("0.00");

        // 🧹 Clear inputs
        txtQty.clear();
        txtServiceCharge.clear();
        txtPaidAmount.clear();
        txtBarcode.clear();

        // 🧹 Reset material selection
        cmbMaterialCode.getSelectionModel().clearSelection();
        lblDescription.setText("");
        lblUnitPrice.setText("");
        lblQtyOnHand.setText("");

        // 🧹 Reset payment
        cmbPaymentMethod.getSelectionModel().clearSelection();
        chequePane.setVisible(false);

        // 🧹 Clear cheque fields
        txtChequeNo.clear();
        txtBank.clear();
        txtBranch.clear();
        txtChequeDate.clear();
        txtCustomerName.clear();
        txtCustomerPhone.clear();

        // 🧹 Focus back to barcode (POS style)
        Platform.runLater(() -> txtBarcode.requestFocus());
    }

    private void applyMaterialToUI(MaterialDetailsDTO dto) {

        if (dto == null) return;

        // Sync combos
        cmbMaterialCode.setValue(dto.getCode());

        // Labels
        lblDescription.setText(dto.getDescription());
        int stockQty = dto.getQtyOnHand();
        String category = dto.getCategory();

        if ("Oil".equalsIgnoreCase(category == null ? "" : category.trim())) {
            lblQtyOnHand.setText(
                    String.format(Locale.US, "%.3f L", stockQty / 1000.0)
            );
        } else {
            lblQtyOnHand.setText(String.valueOf(stockQty));
        }

        // Prices (🔥 update controller level variables)
        retailPrice = dto.getUnitPrice();
        wholesalePrice = dto.getWholesalePrice();

        // Apply selected price type
        if ("WHOLESALE".equals(cmbPriceType.getValue())) {
            lblUnitPrice.setText(String.valueOf(wholesalePrice));
        } else {
            lblUnitPrice.setText(String.valueOf(retailPrice));
        }

        // Unit handling
        if ("OIL".equalsIgnoreCase(dto.getCategory())) {
            cmbUnit.setDisable(false);
            cmbUnit.setValue("ML");
        } else {
            cmbUnit.setDisable(true);
            cmbUnit.setValue("PCS");
        }
    }

    private void loadMaterialDescriptions() {
        try {
            List<MaterialDetailsDTO> list = materialDetailBO.loadAll();

            materialMap.clear();
            allMaterialDescriptions.clear();

            for (MaterialDetailsDTO dto : list) {
                String display =
                        dto.getCode()
                                + " | "
                                + dto.getDescription()
                                + " | "
                                + (dto.getBrand() == null ? "" : dto.getBrand());

                materialMap.put(display, dto);
                allMaterialDescriptions.add(display);
            }

            cmbMaterialDesc.setItems(FXCollections.observableArrayList(allMaterialDescriptions));
            setupMaterialDescriptionFilter();

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to load materials!").show();
        }
    }

//    private void setupMaterialDescriptionFilter() {
//
//        cmbMaterialDesc.setEditable(true);
//
//        cmbMaterialDesc.getEditor().textProperty().addListener(
//                (obs, oldVal, newVal) -> {
//
//                    if (isUpdatingMaterialDesc || materialSelectionInProgress) {
//                        return;
//                    }
//
//                    TextField editor = cmbMaterialDesc.getEditor();
//
//                    int caretPos = editor.getCaretPosition();
//
//                    String query = newVal == null
//                            ? ""
//                            : newVal.toLowerCase().trim();
//
//                    isUpdatingMaterialDesc = true;
//
//                    try {
//
//                        if (query.isEmpty()) {
//
//                            cmbMaterialDesc.setItems(
//                                    FXCollections.observableArrayList(
//                                            allMaterialDescriptions
//                                    )
//                            );
//
//                        } else {
//
//                            ObservableList<String> filtered =
//                                    allMaterialDescriptions.stream()
//                                            .filter(item ->
//                                                    item.toLowerCase().contains(query)
//                                            )
//                                            .collect(Collectors.toCollection(
//                                                    FXCollections::observableArrayList
//                                            ));
//
//                            cmbMaterialDesc.setItems(filtered);
//                        }
//
//                        if (!cmbMaterialDesc.isShowing() && editor.isFocused()) {
//                            cmbMaterialDesc.show();
//                        }
//
//                    } finally {
//                        isUpdatingMaterialDesc = false;
//                    }
//                }
//        );
//    }



    private void setupMaterialDescriptionFilter() {

        cmbMaterialDesc.setEditable(true);

        TextField editor = cmbMaterialDesc.getEditor();

        // Search filtering
        editor.textProperty().addListener((obs, oldVal, newVal) -> {

            if (isUpdatingMaterialDesc || materialSelectionInProgress) {
                return;
            }

            String query = newVal == null
                    ? ""
                    : newVal.toLowerCase().trim();

            isUpdatingMaterialDesc = true;

            try {

                ObservableList<String> filtered =
                        allMaterialDescriptions.stream()
                                .filter(item ->
                                        item.toLowerCase().contains(query)
                                )
                                .collect(Collectors.toCollection(
                                        FXCollections::observableArrayList
                                ));

                cmbMaterialDesc.setItems(filtered);

                if (!filtered.isEmpty() && editor.isFocused()) {

                    if (!cmbMaterialDesc.isShowing()) {
                        cmbMaterialDesc.show();
                    }

                } else {
                    cmbMaterialDesc.hide();
                }

            } finally {
                isUpdatingMaterialDesc = false;
            }
        });

        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {

            if (event.getCode() == KeyCode.SPACE) {

                event.consume();

                editor.replaceSelection(" ");
            }
        });

        // Detect popup opening
        cmbMaterialDesc.showingProperty().addListener(
                (obs, oldValue, newValue) -> {

                    if (newValue) {
                        Platform.runLater(
                                this::installMaterialPopupSpaceHandler
                        );
                    }
                }
        );
    }

    private void installMaterialPopupSpaceHandler() {

        if (!cmbMaterialDesc.isShowing()) {
            return;
        }

        Window mainWindow = cmbMaterialDesc.getScene().getWindow();

        for (Window window : Window.getWindows()) {

            if (window == mainWindow || !window.isShowing()) {
                continue;
            }

            Scene popupScene = window.getScene();

            if (popupScene == null) {
                continue;
            }

            if (materialPopupScene == popupScene) {
                continue;
            }

            materialPopupScene = popupScene;

            popupScene.addEventFilter(
                    KeyEvent.KEY_PRESSED,
                    event -> {

                        if (event.getCode() == KeyCode.SPACE
                                && cmbMaterialDesc.isShowing()) {

                            event.consume();

                            TextField editor =
                                    cmbMaterialDesc.getEditor();

                            editor.requestFocus();
                            editor.replaceSelection("");
                        }
                    }
            );
        }
    }

    @FXML
    void cmbMaterialDescOnAction(ActionEvent event) {

        if (materialSelectionInProgress) {
            return;
        }

        String selected = cmbMaterialDesc.getValue();

        if (selected == null || selected.trim().isEmpty()) {
            return;
        }

        MaterialDetailsDTO dto = materialMap.get(selected);

        if (dto == null) {
            return;
        }

        materialSelectionInProgress = true;

        try {
            applyMaterialToUI(dto);

            cmbMaterialDesc.hide();
            cmbMaterialDesc.getSelectionModel().clearSelection();
            cmbMaterialDesc.setValue(null);
            cmbMaterialDesc.getEditor().clear();

            // Next search එකට all materials load කරන්න
            cmbMaterialDesc.setItems(
                    FXCollections.observableArrayList(materialMap.keySet())
            );

        } finally {
            materialSelectionInProgress = false;
        }

        Platform.runLater(() -> {
            materialSelectionInProgress = true;

            try {
                cmbMaterialDesc.hide();
                cmbMaterialDesc.setValue(null);
                cmbMaterialDesc.getEditor().clear();
            } finally {
                materialSelectionInProgress = false;
            }

            txtQty.requestFocus();
        });
    }
    private void setupArrowNavigation(Control current, Control next, Control previous) {

        current.addEventFilter(KeyEvent.KEY_PRESSED, event -> {

            switch (event.getCode()) {

                case ENTER:
                case DOWN:
                    if (next != null) {
                        next.requestFocus();
                        event.consume();
                    }
                    break;

                case UP:
                    if (previous != null) {
                        previous.requestFocus();
                        event.consume();
                    }
                    break;
            }
        });
    }

    private double convertToBaseUnit(double qty, String unit) {

        if (unit == null) return qty;

        switch (unit) {
            case "L":
                return qty * 1000;     // 1L = 1000ml
            default: // ML
                return qty;
        }
    }

    @FXML
    void cmbPriceTypeOnAction(ActionEvent event) {

        if (cmbPriceType.getValue() == null) return;

        if ("WHOLESALE".equals(cmbPriceType.getValue())) {
            lblUnitPrice.setText(String.valueOf(wholesalePrice));
        } else {
            lblUnitPrice.setText(String.valueOf(retailPrice));
        }

        txtQty.requestFocus();
    }


    private void refreshPage() {
        try {
            AnchorPane pane = FXMLLoader.load(
                    getClass().getResource("/view/orders_form.fxml")
            );

            root.getChildren().setAll(pane);

            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private void saveAgentCommissionIfNeeded(String orderId, double orderTotal) {

        try {

            String agent = txtAgentName.getText().trim();
            if (agent.isEmpty()) return;

            double commissionRate = txtCommissionRate.getText().isEmpty() ? 0.0 :
                    Double.parseDouble(txtCommissionRate.getText().trim()) / 100;
            double commissionAmount = orderTotal * commissionRate;


            AgentCommissionDTO dto =
                    new AgentCommissionDTO(
                            "AC" + System.nanoTime(),
                            orderId,
                            agent,
                            commissionRate,
                            commissionAmount,
                            orderTotal,
                            0,
                            LocalDate.now().toString()
                    );

            boolean saved = commissionBO.saveCommission(dto);

            if (saved) {
                new Alert(Alert.AlertType.INFORMATION, "Agent commission saved successfully!").show();
            } else {
                new Alert(Alert.AlertType.ERROR, "Failed to save agent commission!").show();
            }


        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
