package lk.ijse.AutoCareCenter.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.PaymentBO;
import lk.ijse.AutoCareCenter.bo.custom.PurchaseOrderBO;
import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.entity.Payment;
import lk.ijse.AutoCareCenter.model.tm.PaymentTm;

import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentViewController {

    @FXML
    private TableColumn<?, ?> ColDescription;

    @FXML
    private TableColumn<?, ?> ColDate;

    @FXML
    private TableColumn<?, ?> ColId;

    @FXML
    private TableColumn<?, ?> ColOrderId;

    @FXML
    private Label lblDailyIncome;

    @FXML
    private Label lblMonthlyIncome;

    @FXML
    private Label lblDailyProfit;

    @FXML
    private Label lblMonthlyProfit;

    @FXML
    private Label lblYearlyProfit;

    @FXML
    private TextField txtSearchDescription;

    @FXML
    private ComboBox<String> cmbPaymentMethod;

    @FXML
    private ComboBox<String> cmbDateFilter;
    @FXML
    private Label lblYearlyIncome;

    @FXML
    private TableColumn<?, ?> colCharge;

    @FXML
    private Label lblTotalStockCost;

    @FXML
    private TableColumn<?, ?> ColDiscount;

    @FXML
    private TableColumn<?, ?> colCode;

    @FXML
    private TableColumn<PaymentTm, String> colQty;

    @FXML
    private TableColumn<PaymentTm, Double> colTotal;

    @FXML
    private TableColumn<?, ?> colUnitPrice;

    @FXML
    private AnchorPane root;


    @FXML
    private TableView<PaymentTm> tblPayments;


    private ObservableList<PaymentTm> masterList = FXCollections.observableArrayList();
    private final Map<String, String> paymentMethodMap = new HashMap<>();

    PurchaseOrderBO purchaseOrderBO = (PurchaseOrderBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.PO);
    PaymentBO paymentBO = (PaymentBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.PAYMENT);

    public void initialize() {
        ColId.setCellValueFactory(new PropertyValueFactory<>("id"));
        ColDescription.setCellValueFactory(new PropertyValueFactory<>("description"));


        colQty.setCellValueFactory(cellData -> {
            PaymentTm payment = cellData.getValue();

            int qty = payment.getQty();
            String code = payment.getCode();

            String displayQty;

            if (code != null && code.toUpperCase().startsWith("OIL")) {
                if (qty >= 1000 && qty % 1000 == 0) {
                    displayQty = (qty / 1000) + " L";
                } else {
                    displayQty = qty + " ML";
                }
            } else {
                displayQty = String.valueOf(qty);
            }

            return new javafx.beans.property.SimpleStringProperty(displayQty);
        });

        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colCharge.setCellValueFactory(new PropertyValueFactory<>("service_charge"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("Total"));

        colTotal.setCellFactory(column -> new TableCell<PaymentTm, Double>() {

            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);

                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", value));
                }
            }
        });

        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        ColOrderId.setCellValueFactory(new PropertyValueFactory<>("OrderId"));
        ColDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        ColDiscount.setCellValueFactory(new PropertyValueFactory<>("discount"));

        cmbDateFilter.setItems(FXCollections.observableArrayList(
                "Today",
                "Last 7 Days",
                "This Month",
                "This Year",
                "All"
        ));

        cmbDateFilter.setValue("All");
        loadAllPayments();
        loadProfitSummary();
        loadTotalStockCost();

        cmbPaymentMethod.setItems(FXCollections.observableArrayList(
                "All",
                "CASH",
                "CARD",
                "CHEQUE"
        ));

        cmbPaymentMethod.setValue("All");



        tblPayments.setRowFactory(table -> {
            TableRow<PaymentTm> row = new TableRow<>();

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() != 2 || row.isEmpty()) {
                    return;
                }

                PaymentTm selectedPayment = row.getItem();
                String orderId = selectedPayment.getOrderId();

                double orderTotal = masterList.stream()
                        .filter(payment ->
                                orderId.equals(payment.getOrderId()))
                        .mapToDouble(PaymentTm::getTotal)
                        .sum();

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Order Total");
                alert.setHeaderText("Order ID: " + orderId);
                alert.setContentText(
                        "Final Total: Rs. " +
                                String.format("%.2f", orderTotal)
                );

                alert.showAndWait();
            });

            return row;
        });

    }
        private void loadAllPayments() {
        try {
            List<Payment> list = purchaseOrderBO.loadAll();
            loadPaymentMethods();
            masterList.clear();

            for (Payment dto : list) {
                String description = purchaseOrderBO.getDescriptionByCode(dto.getCode());
                double unitCost = purchaseOrderBO.getUnitCostByCode(dto.getCode()); // 👈 add this method in BO/DAO

                // final total = (unitPrice * qty) + service_charge - discount
                String code = dto.getCode();

                boolean isOil = code != null
                        && code.toUpperCase().startsWith("OIL");

                double itemTotal;

                if (isOil) {
                    // Oil quantity stored in ML, price per L
                    itemTotal = (dto.getQty() / 1000.0) * dto.getUnitPrice();
                } else {
                    // Other items sold by PCS
                    itemTotal = dto.getQty() * dto.getUnitPrice();
                }

                double finalTotal = dto.getTotal()
                        + dto.getService_charge()
                        - dto.getDiscount();

                masterList.add(new PaymentTm(
                        dto.getId(),
                        dto.getOrderId(),
                        dto.getCode(),           // Actual material code
                        dto.getQty(),
                        dto.getUnitPrice(),
                        dto.getService_charge(),
                        finalTotal,
                        dto.getDescription(),  // Payment method (CASH etc.)
                        dto.getDate(),
                        dto.getDiscount(),
                        unitCost
                ));
            }

            tblPayments.setItems(masterList);
            calculateIncome();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void cmbDateFilterOnAction(ActionEvent event) {
        applyFilters();

    }

    private void calculateIncome() {

        double dailyIncome = 0;
        double monthlyIncome = 0;
        double yearlyIncome = 0;

        LocalDate today = LocalDate.now();

        for (PaymentTm tm : masterList) {

            // "2025-12-27 14:56:13" → "2025-12-27"
            String dateOnly = tm.getDate().split(" ")[0];
            LocalDate paymentDate = LocalDate.parse(dateOnly);

            double amount = tm.getTotal(); // Already adjusted final total

            // Daily
            if (paymentDate.equals(today)) {
                dailyIncome += amount;
            }

            // Monthly
            if (paymentDate.getMonth() == today.getMonth()
                    && paymentDate.getYear() == today.getYear()) {
                monthlyIncome += amount;
            }

            // Yearly
            if (paymentDate.getYear() == today.getYear()) {
                yearlyIncome += amount;
            }
        }

        lblDailyIncome.setText(String.format("%.2f", dailyIncome));
        lblMonthlyIncome.setText(String.format("%.2f", monthlyIncome));
        lblYearlyIncome.setText(String.format("%.2f", yearlyIncome));
    }

    public void btnDeleteOnAction(ActionEvent actionEvent) {
        // Optional: Delete payment
    }
    private void loadPaymentMethods() throws Exception {

        paymentMethodMap.clear();

        ResultSet rs = SqlUtil.execute(
                "SELECT id, description FROM payment"
        );

        try {
            while (rs.next()) {
                String paymentId = rs.getString("id");
                String method = rs.getString("description");

                paymentMethodMap.put(
                        paymentId,
                        method == null ? "" : method.trim()
                );
            }
        } finally {
            rs.close();
        }
    }

    public void btnBackOnAction(ActionEvent actionEvent) {
        // Optional: Back navigation
    }

    public void getMaterials(MouseEvent mouseEvent) {
        // Optional: Material selection on click
    }

    public void txtDescriptionOnKeyReleased(KeyEvent keyEvent) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllPayments();
            return;
        }

        ObservableList<PaymentTm> filteredList = FXCollections.observableArrayList();
        for (PaymentTm tm : tblPayments.getItems()) {
            if (tm.getCode().toLowerCase().contains(searchText)) {
                filteredList.add(tm);
            }
        }
        tblPayments.setItems(filteredList);
    }

    public void btnSearchOnAction(ActionEvent actionEvent) {
        String searchText = txtSearchDescription.getText().trim().toLowerCase();

        if (searchText.isEmpty()) {
            loadAllPayments();
            return;
        }

        ObservableList<PaymentTm> filteredList = FXCollections.observableArrayList();

        for (PaymentTm tm : tblPayments.getItems()) {
            if (tm.getCode().toLowerCase().contains(searchText)) {
                filteredList.add(tm);
            }
        }

        tblPayments.setItems(filteredList);

        if (filteredList.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No results found for '" + searchText + "'").show();
        }
    }

    public void btnResetOnAction(ActionEvent actionEvent) {
        txtSearchDescription.clear();
        loadAllPayments();
    }

    private void loadProfitSummary() {
        try {
            lblDailyProfit.setText(
                    String.format("%.2f", paymentBO.getDailyProfit())
            );
            lblMonthlyProfit.setText(
                    String.format("%.2f", paymentBO.getMonthlyProfit())
            );
            lblYearlyProfit.setText(
                    String.format("%.2f", paymentBO.getYearlyProfit())
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void cmbPaymentMethodOnAction(ActionEvent event) {

        applyFilters();
    }

    private void applyFilters() {

        String selectedMethod = cmbPaymentMethod.getValue();
        String selectedDate = cmbDateFilter.getValue();

        // 🔹 Special case: All Payments & All Dates
        if(selectedMethod.equals("All") && selectedDate.equals("All")) {
            loadAllPayments();       // Show all rows
            loadProfitSummary();     // Use BO layer summary values
            return;
        }

        ObservableList<PaymentTm> filteredList = FXCollections.observableArrayList();
        LocalDate today = LocalDate.now();

        for (PaymentTm tm : masterList) {

            String dateOnly = tm.getDate().split(" ")[0];
            LocalDate paymentDate = LocalDate.parse(dateOnly);

            // Payment Method filter (description ekata balala)
            String paymentMethod = paymentMethodMap.getOrDefault(
                    tm.getId(), ""
            );

            boolean matchesMethod =
                    "All".equalsIgnoreCase(selectedMethod)
                            || selectedMethod.equalsIgnoreCase(paymentMethod);

            // Date filter
            boolean matchesDate = switch (selectedDate) {
                case "Today" -> paymentDate.equals(today);
                case "Last 7 Days" -> !paymentDate.isBefore(today.minusDays(7));
                case "This Month" ->
                        paymentDate.getMonth() == today.getMonth() &&
                                paymentDate.getYear() == today.getYear();
                case "This Year" ->
                        paymentDate.getYear() == today.getYear();
                default -> true;
            };

            if (matchesMethod && matchesDate) {
                filteredList.add(tm);
            }
        }

        tblPayments.setItems(filteredList);

        // 🔹 Update Income & Profit based on filtered list
//        calculateFilteredIncome(filteredList);
//        calculateFilteredProfit(filteredList);
    }
    private void loadTotalStockCost() {
        try {
            String sql = "SELECT COALESCE(SUM(unitCost * qtyOnHand), 0) " +
                    "AS totalStockCost " +
                    "FROM material_details " +
                    "WHERE status = 'Active'";

            ResultSet rs = SqlUtil.execute(sql);

            try {
                if (rs.next()) {
                    double totalStockCost = rs.getDouble("totalStockCost");

                    lblTotalStockCost.setText(
                            String.format("Rs. %,.2f", totalStockCost)
                    );
                }
            } finally {
                rs.close();
            }

        } catch (Exception e) {
            e.printStackTrace();
            lblTotalStockCost.setText("Rs. 0.00");
        }
    }

    private void calculateFilteredProfit(ObservableList<PaymentTm> list) {
        double totalProfit = 0;

        for (PaymentTm tm : list) {
            // totalProfit = (sell price - cost) * qty
            boolean isOil = tm.getCode() != null
                    && tm.getCode().toUpperCase().startsWith("OIL");

            double cost = isOil
                    ? (tm.getQty() / 1000.0) * tm.getUnitCost()
                    : tm.getQty() * tm.getUnitCost();

            double profit = tm.getTotal() - cost;
            totalProfit += profit;
        }

        // Update labels based on selected date filter
        String selectedDate = cmbDateFilter.getValue();

        switch (selectedDate) {
            case "Today":
                lblDailyProfit.setText(String.format("%.2f", totalProfit));
                lblMonthlyProfit.setText("0.00");
                lblYearlyProfit.setText("0.00");
                break;
            case "This Month":
                lblMonthlyProfit.setText(String.format("%.2f", totalProfit));
                lblDailyProfit.setText("0.00");
                lblYearlyProfit.setText("0.00");
                break;
            case "This Year":
                lblYearlyProfit.setText(String.format("%.2f", totalProfit));
                lblDailyProfit.setText("0.00");
                lblMonthlyProfit.setText("0.00");
                break;
            default: // All
                lblDailyProfit.setText(String.format("%.2f", totalProfit));
                lblMonthlyProfit.setText(String.format("%.2f", totalProfit));
                lblYearlyProfit.setText(String.format("%.2f", totalProfit));
        }
    }
    private void calculateFilteredIncome(ObservableList<PaymentTm> list) {

        double total = 0;

        for (PaymentTm tm : list) {
            total += tm.getTotal();
        }

        String selectedDate = cmbDateFilter.getValue();

        switch (selectedDate) {
            case "Today":
                lblDailyIncome.setText(String.format("%.2f", total));
                lblMonthlyIncome.setText("0.00");
                lblYearlyIncome.setText("0.00");
                break;

            case "This Month":
                lblMonthlyIncome.setText(String.format("%.2f", total));
                lblDailyIncome.setText("0.00");
                lblYearlyIncome.setText("0.00");
                break;

            case "This Year":
                lblYearlyIncome.setText(String.format("%.2f", total));
                lblDailyIncome.setText("0.00");
                lblMonthlyIncome.setText("0.00");
                break;

            default: // All
                lblDailyIncome.setText(String.format("%.2f", total));
                lblMonthlyIncome.setText(String.format("%.2f", total));
                lblYearlyIncome.setText(String.format("%.2f", total));
        }
    }
}
