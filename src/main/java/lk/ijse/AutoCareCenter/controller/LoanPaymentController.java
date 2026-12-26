package lk.ijse.AutoCareCenter.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import lk.ijse.AutoCareCenter.Util.ReceiptPrintService;
    import lk.ijse.AutoCareCenter.Util.LoanReceiptHtmlRenderer;
    import lk.ijse.AutoCareCenter.Util.LoanSummaryHtmlRenderer;

import lk.ijse.AutoCareCenter.model.LoanReceiptData;
import lk.ijse.AutoCareCenter.model.LoanReceiptItemData;
import lk.ijse.AutoCareCenter.model.LoanSummaryData;
import lk.ijse.AutoCareCenter.model.LoanSummaryRowData;

import javafx.stage.Window;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import net.sf.jasperreports.engine.export.JRPrintServiceExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimplePrintServiceExporterConfiguration;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintServiceAttributeSet;
import javax.print.attribute.standard.PrinterName;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import javafx.scene.layout.GridPane;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.CustomerBO;
import lk.ijse.AutoCareCenter.bo.custom.LoanBO;
import lk.ijse.AutoCareCenter.Util.FinancialMath;
import lk.ijse.AutoCareCenter.entity.Customer;
import lk.ijse.AutoCareCenter.model.CustomerDTO;
import lk.ijse.AutoCareCenter.model.LoanDTO;
import lk.ijse.AutoCareCenter.model.LoanItemDTO;
import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;
import lk.ijse.AutoCareCenter.model.tm.LoanTm;
import lk.ijse.AutoCareCenter.model.tm.OrdersTm;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class LoanPaymentController {

    @FXML
    private Button btnClear, btnPay, btnSaveLoan;
    @FXML
    private Label lblBalance, lblDescription, lblTotal, lblOrderId, lblUnitPrice;
    @FXML
    private ComboBox<?> cmbMaterialCode;
    @FXML
    private Label lblLoanId;
    @FXML private TableView<OrdersTm> tblOrderCart;
    @FXML private TableColumn<OrdersTm, String> colItemCode;
    @FXML private TableColumn<OrdersTm, String> colDescription;
    @FXML private TableColumn<OrdersTm, Integer> colQty;
    @FXML private TableColumn<OrdersTm, Double> colUnitPrice;
    @FXML private TableColumn<OrdersTm, Double> colCharge;
    @FXML private TableColumn<OrdersTm, Double> colTotal;
    @FXML private TableColumn<OrdersTm, Void> colAction;

    @FXML private TextField txtDownPayment;
    @FXML private TextField txtPayAmount;
    @FXML private TextField txtPhone;
    @FXML private TextField txtQty;
    @FXML private TextField txtServiceCharge;
    @FXML
    private ComboBox<Customer> cmbCustomer;
    @FXML
    private TextField txtAddress;
    // Loan Table
    @FXML private TableView<LoanTm> tblLoans;
    @FXML private TableColumn<LoanTm, String> colLoanId;
    @FXML private TableColumn<LoanTm, String> colOrderId;
    @FXML private TableColumn<LoanTm, String> colCustName;
    @FXML private TableColumn<LoanTm, String> colPhone;
    @FXML private TableColumn<LoanTm, Double> colTotalAmount;
    @FXML private TableColumn<LoanTm, Double> colPaidAmount;
    @FXML private TableColumn<LoanTm, Double> colRemainingAmount;
    @FXML private TableColumn<LoanTm, String> colNextDue;
    @FXML private TableColumn<LoanTm, String> colStatus;
    @FXML private TableColumn<LoanTm, Void> colActions;

    private final LoanBO loanBO = (LoanBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.LOAN);
    private final CustomerBO customerBO = (CustomerBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.CUSTOMER);
    private ObservableList<Customer> customerObservableList = FXCollections.observableArrayList();
    private List<OrdersTm> ordersList;
    private List<Customer> customerList = new ArrayList<>();
    private Runnable onLoanSaved;
    private final Set<String> openPaymentDialogs = new HashSet<>();
    private double discountAmount = 0.0;

    public void initialize() {
        setupOrderTable();
        setupLoanTable();

        txtDownPayment.textProperty().addListener((obs, oldVal, newVal) -> calculateTotal());

        loadNextId();
        loadAllLoans();
        loadCustomers();
        cmbCustomer.setOnAction(e -> setCustomerData());

        // ------------------ Add row click listener ------------------
        tblLoans.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                loadLoanItems(newSelection.getLoanId());
            }
        });
    }

    // ------------------ Table Setup ------------------

    private void setupOrderTable() {
        colItemCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
//        colCharge.setCellValueFactory(new PropertyValueFactory<>("service_charge"));
        colCharge.setCellValueFactory(
                new PropertyValueFactory<>("finalTotal")
        );
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        colAction.setCellFactory(param -> new TableCell<OrdersTm, Void>() {
            private final Button btn = new Button("Remove");

            {
                btn.setStyle("-fx-background-color: #e53935; -fx-text-fill:white;");
                btn.setCursor(Cursor.HAND);
                btn.setOnAction(e -> {
                    OrdersTm selected = getTableView().getItems().get(getIndex());
                    getTableView().getItems().remove(selected);
                    calculateTotal();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void setupLoanTable() {
        colLoanId.setCellValueFactory(new PropertyValueFactory<>("loanId"));
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colCustName.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colTotalAmount.setCellValueFactory(new PropertyValueFactory<>("total"));
        colPaidAmount.setCellValueFactory(new PropertyValueFactory<>("paid"));
        colRemainingAmount.setCellValueFactory(new PropertyValueFactory<>("remaining"));
        colNextDue.setCellValueFactory(new PropertyValueFactory<>("nextDue"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colActions.setCellFactory(param -> new TableCell<LoanTm, Void>() {
            private final Button btn = new Button("Pay");

            {
                btn.setStyle("-fx-background-color:#43a047; -fx-text-fill:white;");
                btn.setCursor(Cursor.HAND);

                btn.setOnAction(e -> {
                    LoanTm tm = getTableView().getItems().get(getIndex());
                    btn.setDisable(true);
                    try {
                        openPaymentWindow(tm);
                    } finally {
                        btn.setDisable(false);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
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
    // ------------------ Load Loans ------------------

    private void loadAllLoans() {
        try {
            List<LoanDTO> list = loanBO.getAllLoans();
            ObservableList<LoanTm> obList = FXCollections.observableArrayList();
            for (LoanDTO d : list) {
                obList.add(new LoanTm(
                        d.getLoanId(),
                        d.getOrderId(),
                        d.getCustomerName(),
                        d.getPhone(),
                        d.getTotal(),
                        d.getPaid(),
                        d.getRemaining(),
                        d.getNextDue(),
                        d.getStatus(),
                        d.getDate()
                ));
            }

            tblLoans.setItems(obList);

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to load loans!").show();
        }
    }
    private void loadLoanItems(String loanId) {
        try {
            List<LoanItemDTO> items = loanBO.getLoanItems(loanId);
            ObservableList<OrdersTm> obList = FXCollections.observableArrayList();

            for (LoanItemDTO item : items) {

                obList.add(new OrdersTm(
                        item.getCode(),
                        item.getItemName(),
                        item.getQty()
                ));
            }

            tblOrderCart.setItems(obList);
            calculateTotal();

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to load loan items!").show();
        }
    }

    // ------------------ Payment Window ------------------
    @FXML
    private void openPaymentWindow(LoanTm loan) {
        if (!openPaymentDialogs.add(loan.getLoanId())) {
            return;
        }

        try {
            Dialog<LoanPaymentEntry> dialog = new Dialog<>();
            dialog.setTitle("Loan Payment");
            dialog.setHeaderText("Record a collection for " + loan.getLoanId());
            ButtonType recordButton = new ButtonType("Record Payment", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().setAll(recordButton, ButtonType.CANCEL);

            TextField amountField = new TextField();
            amountField.setPromptText("Amount received");
            ComboBox<String> paymentMethod = new ComboBox<>(
                    FXCollections.observableArrayList("CASH", "CARD", "CHEQUE")
            );
            paymentMethod.setValue("CASH");
            GridPane fields = new GridPane();
            fields.setHgap(12);
            fields.setVgap(10);
            fields.addRow(0, new Label("Amount received:"), amountField);
            fields.addRow(1, new Label("Payment method:"), paymentMethod);
            dialog.getDialogPane().setContent(fields);

            Button record = (Button) dialog.getDialogPane().lookupButton(recordButton);
            record.addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    BigDecimal amount = FinancialMath.money(new BigDecimal(amountField.getText().trim()));
                    if (amount.signum() <= 0) {
                        throw new IllegalArgumentException("Payment amount must be greater than zero.");
                    }
                    if (paymentMethod.getValue() == null) {
                        throw new IllegalArgumentException("Choose a payment method.");
                    }
                } catch (RuntimeException validationError) {
                    new Alert(Alert.AlertType.ERROR, validationError.getMessage()).show();
                    event.consume();
                }
            });
            dialog.setResultConverter(button -> {
                if (button != recordButton) {
                    return null;
                }
                return new LoanPaymentEntry(
                        FinancialMath.money(new BigDecimal(amountField.getText().trim())),
                        paymentMethod.getValue()
                );
            });

            dialog.showAndWait().ifPresent(entry -> {
                try {
                    LoanPaymentDTO dto = new LoanPaymentDTO(
                            UUID.randomUUID().toString(),
                            loan.getLoanId(),
                            entry.amount().doubleValue(),
                            LocalDate.now(),
                            loan.getOrderId(),
                            loan.getCustomerName(),
                            loan.getPhone(),
                            entry.paymentMethod()
                    );
                    boolean ok = loanBO.payLoan(dto);
                    if (ok) {
                        new Alert(Alert.AlertType.INFORMATION, "Payment Successful!").show();
                        loadAllLoans();
                    } else {
                        new Alert(Alert.AlertType.ERROR, "Payment Failed!").show();
                    }
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Loan payment failed: " + e.getMessage()).show();
                }
            });
        } finally {
            openPaymentDialogs.remove(loan.getLoanId());
        }
    }

    private record LoanPaymentEntry(BigDecimal amount, String paymentMethod) {
    }
    // ------------------ Loan Save ------------------

    @FXML
    private void btnSaveLoanOnAction() {

        if (cmbCustomer.getValue() == null || txtPhone.getText().isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Customer details are required!").show();
            return;
        }

        try {
            BigDecimal serviceCharge = txtServiceCharge.getText() == null
                    || txtServiceCharge.getText().trim().isEmpty()
                    ? BigDecimal.ZERO
                    : FinancialMath.money(new BigDecimal(txtServiceCharge.getText().trim()));
            if (serviceCharge.signum() < 0) {
                new Alert(Alert.AlertType.ERROR, "Service charge cannot be negative.").show();
                return;
            }
            BigDecimal total = FinancialMath.money(new BigDecimal(lblTotal.getText().trim()));
            BigDecimal downPayment = txtDownPayment.getText().trim().isEmpty()
                    ? BigDecimal.ZERO.setScale(2)
                    : FinancialMath.money(new BigDecimal(txtDownPayment.getText().trim()));
            if (downPayment.signum() < 0 || downPayment.compareTo(total) > 0) {
                new Alert(
                        Alert.AlertType.ERROR,
                        "Down payment must be between Rs. 0.00 and the loan total."
                ).show();
                return;
            }
            BigDecimal balance = FinancialMath.money(total.subtract(downPayment));

            List<LoanItemDTO> items = tblOrderCart.getItems().stream()
                    .map(tm -> new LoanItemDTO(
                            lblLoanId.getText(),
                            tm.getDescription(),
                            tm.getCode(),
                            tm.getQty()
                    ))
                    .collect(Collectors.toList());

            String customerName = String.valueOf(cmbCustomer.getValue());
            LoanDTO dto = new LoanDTO(
                    lblLoanId.getText(),
                    lblOrderId.getText(),
                    customerName,
                    txtPhone.getText(),
                    total.doubleValue(),
                    downPayment.doubleValue(),
                    balance.doubleValue(),
                    null,
                    "ONGOING",
                    LocalDate.now().toString(),
                    items
            );

            boolean saved = loanBO.save(dto);
            Alert saveAlert = new Alert(
                    saved ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR,
                    saved ? "Loan Saved Successfully!" : "Loan Save Failed!"
            );

            saveAlert.showAndWait();
            if (saved) {
                loadAllLoans();

                Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                confirmAlert.setTitle("Print Bill");
                confirmAlert.setHeaderText("Loan Saved Successfully!");
                confirmAlert.setContentText("Do you want to print the bill?");

                ButtonType btnYes = new ButtonType("Yes", ButtonBar.ButtonData.YES);
                ButtonType btnNo = new ButtonType("No", ButtonBar.ButtonData.NO);

                confirmAlert.getButtonTypes().setAll(btnYes, btnNo);

                confirmAlert.showAndWait().ifPresent(response -> {
                    if (response == btnYes) {
                        printBill();
                    }
                });
                if (onLoanSaved != null) {
                    onLoanSaved.run();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Error while saving loan!").show();
        }
    }

    // ------------------ Utility Methods ------------------

    private void loadNextId() {
        try {
            String currentId = loanBO.currentId();
            System.out.println(currentId);
            lblLoanId.setText(nextId(currentId));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String nextId(String currentId) {
        if (currentId != null) {
            String[] split = currentId.split("L");
            return "L" + (Integer.parseInt(split[1]) + 1);
        }
        return "L1";
    }

    private void calculateTotal() {
        try {
            BigDecimal totalAmount = tblOrderCart.getItems().stream()
                    .map(item -> FinancialMath.money(FinancialMath.decimal(item.getFinalTotal())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            String chargeText = txtServiceCharge.getText();
            BigDecimal serviceCharge = chargeText == null || chargeText.trim().isEmpty()
                    ? BigDecimal.ZERO
                    : FinancialMath.money(new BigDecimal(chargeText.trim()));
            if (serviceCharge.signum() < 0) {
                lblBalance.setText("Service charge cannot be negative");
                return;
            }
            totalAmount = FinancialMath.money(totalAmount.add(serviceCharge));
            BigDecimal downPayment = txtDownPayment.getText() == null
                    || txtDownPayment.getText().trim().isEmpty()
                    ? BigDecimal.ZERO
                    : FinancialMath.money(new BigDecimal(txtDownPayment.getText().trim()));

            lblTotal.setText(totalAmount.toPlainString());
            lblBalance.setText(FinancialMath.money(totalAmount.subtract(downPayment)).toPlainString());
        } catch (NumberFormatException e) {
            lblBalance.setText("Enter valid amounts");
        }
    }

    public void setOrdersList(List<OrdersTm> ordersList) {
        this.ordersList = ordersList;
        tblOrderCart.setItems(FXCollections.observableArrayList(ordersList));
        calculateTotal();
    }

    @FXML
    private void btnBackOnAction() {
        Stage stage = (Stage) tblLoans.getScene().getWindow();
        stage.close();
    }
    public void setOrderId(String orderId) {
        lblOrderId.setText(orderId);
    }

    public void setOnLoanSaved(Runnable onLoanSaved) {
        this.onLoanSaved = onLoanSaved;
    }

    public void setNetTotal(double netTotal) {
        lblTotal.setText(String.valueOf(netTotal));
        calculateTotal();
    }
    public void setServiceCharge(double charge) {
        txtServiceCharge.setText(String.valueOf(charge));
    }
    public void setUnitPrice(double price) {
        lblUnitPrice.setText(String.valueOf(price));
    }
    public void setDescription(String description) {
        lblDescription.setText(description);
    }


    public void openPaymentWindow(ActionEvent actionEvent) {
    }
//    private void printBill() {
//
//        try {
//
//            HashMap<String, Object> map = new HashMap<>();
//
//            map.put("loanId", lblLoanId.getText());
//            map.put("orderId", lblOrderId.getText());
//
//            String customerName = "Guest";
//
//            if (cmbCustomer.getValue() != null) {
//                customerName = cmbCustomer.getValue().getName();
//            }
//
//            map.put("Name", customerName);
//
//            map.put("ServiceCharge", txtServiceCharge.getText());
//            map.put("discount", "0.00");
//            map.put("nettotal", lblTotal.getText());
//
//            map.put(
//                    "downPayment",
//                    txtDownPayment.getText().isEmpty()
//                            ? "0.00"
//                            : txtDownPayment.getText()
//            );
//
//            double balance;
//
//            try {
//                balance = Double.parseDouble(lblBalance.getText());
//            } catch (Exception e) {
//                balance = 0.0;
//            }
//
//            map.put("loanBalance", balance);
//
//
//            // ==============================
//            // TABLE DATA
//            // ==============================
//
//            ObservableList<OrdersTm> items =
//                    tblOrderCart.getItems();
//
//            JRBeanCollectionDataSource dataSource =
//                    new JRBeanCollectionDataSource(items);
//
//
//            // ==============================
//            // LOAD REPORT
//            // ==============================
//
//            InputStream resource =
//                    getClass().getResourceAsStream(
//                            "/Reports/LoanReceipt.jrxml"
//                    );
//
//            if (resource == null) {
//
//                new Alert(
//                        Alert.AlertType.ERROR,
//                        "LoanReceipt.jrxml not found!"
//                ).show();
//
//                return;
//            }
//
//
//            JasperReport report =
//                    JasperCompileManager.compileReport(resource);
//
//
//            JasperPrint jasperPrint =
//                    JasperFillManager.fillReport(
//                            report,
//                            map,
//                            dataSource
//                    );
//
//
//            // ==============================
//            // FIND XP-80 PRINTER
//            // ==============================
//
//            PrintService selectedPrinter = null;
//
//            PrintService[] printServices =
//                    PrintServiceLookup.lookupPrintServices(
//                            null,
//                            null
//                    );
//
//            for (PrintService printer : printServices) {
//
//                System.out.println(
//                        "Printer Found: " + printer.getName()
//                );
//
//                if (printer.getName()
//                        .toLowerCase()
//                        .contains("xp-80")) {
//
//                    selectedPrinter = printer;
//                    break;
//                }
//            }
//
//
//            if (selectedPrinter == null) {
//
//                new Alert(
//                        Alert.AlertType.ERROR,
//                        "XP-80 printer not found!"
//                ).show();
//
//                return;
//            }
//
//
//            System.out.println(
//                    "Printing to: " + selectedPrinter.getName()
//            );
//
//
//            // ==============================
//            // DIRECT PRINT
//            // ==============================
//
//            JRPrintServiceExporter exporter =
//                    new JRPrintServiceExporter();
//
//            exporter.setExporterInput(
//                    new SimpleExporterInput(jasperPrint)
//            );
//
//
//            SimplePrintServiceExporterConfiguration config =
//                    new SimplePrintServiceExporterConfiguration();
//
//
//            HashPrintServiceAttributeSet attributes =
//                    new HashPrintServiceAttributeSet();
//
//            attributes.add(
//                    new PrinterName(
//                            selectedPrinter.getName(),
//                            null
//                    )
//            );
//
//
//            config.setPrintServiceAttributeSet(attributes);
//
//            // Don't show print dialog
//            config.setDisplayPrintDialog(false);
//
//            // Don't show page dialog
//            config.setDisplayPageDialog(false);
//
//
//            exporter.setConfiguration(config);
//
//            exporter.exportReport();
//
//
//            System.out.println(
//                    "Bill printed successfully to "
//                            + selectedPrinter.getName()
//            );
//
//
//        } catch (Exception e) {
//
//            e.printStackTrace();
//
//            new Alert(
//                    Alert.AlertType.ERROR,
//                    "Printing Error: " + e.getMessage()
//            ).show();
//        }
//    }
private void printBill() {
    System.out.println("DEBUG: printBill() called");
    try {
        String customerName = cmbCustomer.getValue() != null
                ? cmbCustomer.getValue().getName()
                : "Guest";

        BigDecimal serviceCharge = parseMoneyOrZero(
                txtServiceCharge.getText()
        );

        BigDecimal downPayment = parseMoneyOrZero(
                txtDownPayment.getText()
        );

        BigDecimal netTotal = parseMoneyOrZero(
                lblTotal.getText()
        );

        BigDecimal loanBalance = parseMoneyOrZero(
                lblBalance.getText()
        );
        BigDecimal discount = BigDecimal.valueOf(discountAmount);

        List<LoanReceiptItemData> items =
                tblOrderCart.getItems().stream()
                        .map(item -> new LoanReceiptItemData(
                                item.getDescription(),
                                item.getQty(),
                                BigDecimal.valueOf(item.getUnitPrice()),
                                BigDecimal.valueOf(item.getTotal())
                        ))
                        .collect(Collectors.toList());

        LoanReceiptData receipt = new LoanReceiptData(
                lblLoanId.getText(),
                lblOrderId.getText(),
                customerName,
                LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                ),
                items,
                serviceCharge,
                discount,
                netTotal,
                downPayment,
                loanBalance
        );

        Window owner = tblOrderCart.getScene().getWindow();

        System.out.println("DEBUG: Calling printHtml()");
        System.out.println("DEBUG: HTML length = " +

                LoanReceiptHtmlRenderer.render(receipt).length());

        new ReceiptPrintService().printHtml(
                LoanReceiptHtmlRenderer.render(receipt),
                "Gamage Oil Mart Loan Receipt",
                owner,
                () -> System.out.println("Loan receipt printed successfully."),
                () -> System.out.println("Loan receipt printing finished."),
                error -> {
                    error.printStackTrace();
                    new Alert(
                            Alert.AlertType.ERROR,
                            "Loan Receipt Printing Error: " + error.getMessage()
                    ).show();
                }
        );

    } catch (Exception e) {
        e.printStackTrace();

        new Alert(
                Alert.AlertType.ERROR,
                "Printing Error: " + e.getMessage()
        ).show();
    }
}
    private double getTotalRemainingForCustomer(String customerName) {
        double totalRemaining = 0;
        for (LoanTm loan : tblLoans.getItems()) {
            if (loan.getCustomerName().equalsIgnoreCase(customerName)) {
                totalRemaining += loan.getRemaining();
            }
        }
        return totalRemaining;
    }

    //@FXML
//    public void printTotalLoanBill() {
//
//        Customer selectedCustomer = cmbCustomer.getValue();
//
//        if (selectedCustomer == null) {
//            new Alert(
//                    Alert.AlertType.WARNING,
//                    "කරුණාකර පාරිභෝගිකයෙකු තෝරන්න!"
//            ).show();
//            return;
//        }
//
//        try {
//            String targetName = selectedCustomer.getName();
//            double grandTotal = 0;
//
//            List<LoanTm> reportDataList = new ArrayList<>();
//
//            // Selected customer's loans
//            for (LoanTm loan : tblLoans.getItems()) {
//
//                if (loan.getCustomerName().equalsIgnoreCase(targetName)) {
//
//                    reportDataList.add(loan);
//
//                    // Remaining loan balance
//                    grandTotal += loan.getRemaining();
//                }
//            }
//
//            // No loans found
//            if (reportDataList.isEmpty()) {
//
//                new Alert(
//                        Alert.AlertType.INFORMATION,
//                        "මෙම පාරිභෝගිකයාට දැනට හිඟ ණය මුදල් නොමැත."
//                ).show();
//
//                return;
//            }
//
//            // Report parameters
//            HashMap<String, Object> map = new HashMap<>();
//
//            map.put("custName", targetName);
//            map.put("custPhone", selectedCustomer.getPhone());
//            map.put("grandTotalRemaining", grandTotal);
//            map.put("printedDate", LocalDate.now().toString());
//
//            // Report data
//            JRBeanCollectionDataSource dataSource =
//                    new JRBeanCollectionDataSource(reportDataList);
//
//            // Compile/load report
//            JasperReport report =
//                    lk.ijse.AutoCareCenter.Util.ReportUtil
//                            .getCompiledReport(
//                                    "/Reports/CustomerLoanSummary.jrxml"
//                            );
//
//            // Fill report
//            JasperPrint print =
//                    JasperFillManager.fillReport(
//                            report,
//                            map,
//                            dataSource
//                    );
//
//            // ==========================================
//            // DIRECT PRINT - NO PREVIEW / NO DIALOG
//            // ==========================================
//            JasperPrintManager.printReport(print, false);
//
//            System.out.println(
//                    "Customer loan statement printed successfully!"
//            );
//
//        } catch (Exception e) {
//
//            e.printStackTrace();
//
//            new Alert(
//                    Alert.AlertType.ERROR,
//                    "Print කිරීමේදී ගැටලුවක් මතු විය: "
//                            + e.getMessage()
//            ).show();
//        }
//    }
    @FXML
    public void printTotalLoanBill() {

        Customer selectedCustomer = cmbCustomer.getValue();

        if (selectedCustomer == null) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "කරුණාකර පාරිභෝගිකයෙකු තෝරන්න!"
            ).show();
            return;
        }

        try {

            String targetName = selectedCustomer.getName();

            BigDecimal grandTotal = BigDecimal.ZERO;

            List<LoanSummaryRowData> reportDataList =
                    new ArrayList<>();

            for (LoanTm loan : tblLoans.getItems()) {

                if (loan.getCustomerName().equalsIgnoreCase(targetName)) {

                    BigDecimal total = BigDecimal.valueOf(
                            loan.getTotal()
                    );

                    BigDecimal remaining = BigDecimal.valueOf(
                            loan.getRemaining()
                    );

                    reportDataList.add(
                            new LoanSummaryRowData(
                                    loan.getLoanId(),
                                    loan.getOrderId(),
                                    total,
                                    remaining,
                                    loan.getNextDue()
                            )
                    );

                    grandTotal = grandTotal.add(remaining);
                }
            }

            if (reportDataList.isEmpty()) {

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "මෙම පාරිභෝගිකයාට දැනට හිඟ ණය මුදල් නොමැත."
                ).show();

                return;
            }

            LoanSummaryData summary = new LoanSummaryData(
                    targetName,
                    selectedCustomer.getPhone(),
                    LocalDate.now().toString(),
                    reportDataList,
                    grandTotal
            );

            Window owner = tblLoans.getScene().getWindow();

            new ReceiptPrintService().printHtml(
                    LoanSummaryHtmlRenderer.render(summary),
                    "Gamage Oil Mart Customer Loan Summary",
                    owner,
                    () -> System.out.println(
                            "Customer loan summary printed successfully."
                    ),
                    () -> System.out.println(
                            "Customer loan summary printing finished."
                    ),
                    error -> {
                        error.printStackTrace();

                        new Alert(
                                Alert.AlertType.ERROR,
                                "Print කිරීමේදී ගැටලුවක් මතු විය: "
                                        + error.getMessage()
                        ).show();
                    }
            );

        } catch (Exception e) {

            e.printStackTrace();

            new Alert(
                    Alert.AlertType.ERROR,
                    "Print කිරීමේදී ගැටලුවක් මතු විය: "
                            + e.getMessage()
            ).show();
        }
    }
    private BigDecimal parseMoneyOrZero(String value) {

        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }

        return FinancialMath.money(
                new BigDecimal(value.trim())
        );
    }
    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }
}
