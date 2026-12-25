package lk.ijse.AutoCareCenter.controller;

import javafx.concurrent.Task;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.ScrollPane;
import javafx.beans.property.ReadOnlyStringWrapper;
import lk.ijse.AutoCareCenter.Util.PaymentReportCalculator;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.PaymentBO;
import lk.ijse.AutoCareCenter.model.report.EndOfDaySummary;
import lk.ijse.AutoCareCenter.model.report.PaymentOrderSummary;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class PaymentViewController {
    private static final String TEST_RECORD_TOOLTIP =
            "Conservative flag: only IDs that equal TEST/DUMMY or start with either followed by a digit, " +
                    "hyphen, underscore or space are suspected. " +
                    "All records remain included unless this filter is unchecked.";
    @FXML
    private TreeTableView<PaymentTreeRow> tblPayments;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colDateDescription;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colOrderIdCode;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colPaymentMethodQty;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colItemsCountUnit;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colSubtotalUnitPrice;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colDiscount;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colCharge;

    @FXML
    private TreeTableColumn<PaymentTreeRow, String> colNetTotal;

    @FXML
    private TableView<LoanCollectionRecord> tblLoanCollections;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionTransactionId;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionLoanId;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionOrderId;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionCustomer;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionDate;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionMethod;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionAmount;

    @FXML
    private TableColumn<LoanCollectionRecord, String> colCollectionType;

    @FXML
    private TextField txtSearchDescription;

    @FXML
    private ComboBox<String> cmbPaymentMethod;

    @FXML
    private ComboBox<String> cmbDateFilter;

    @FXML
    private CheckBox cbIncludeSuspected;

    @FXML
    private AnchorPane root;

    private final PaymentBO paymentBO =
            (PaymentBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.PAYMENT);
    private List<PaymentOrderSummary> allOrders = List.of();
    private List<LoanCollectionRecord> allLoanCollections = List.of();

    public void initialize() {
        configureTable();
        configureLoanCollectionTable();

        cmbDateFilter.setItems(FXCollections.observableArrayList(
                "Today", "Last 7 Days", "This Month", "This Year", "All"
        ));
        cmbDateFilter.setValue("All");
        cbIncludeSuspected.setSelected(true);
        cbIncludeSuspected.setTooltip(new Tooltip(TEST_RECORD_TOOLTIP));
        tblPayments.setRoot(new TreeItem<>());
        tblPayments.setShowRoot(false);
        tblPayments.setFixedCellSize(-1);
        tblPayments.setRowFactory(table -> new TreeTableRow<>() {
            @Override
            protected void updateItem(PaymentTreeRow item, boolean empty) {
                super.updateItem(item, empty);
                setStyle(!empty && item != null && item.suspectedTestRecord()
                        ? "-fx-background-color: #fff2cc;"
                        : "");
            }
        });

        loadPayments();
    }

    private void configureTable() {
        colDateDescription.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().dateOrDescription()));
        colOrderIdCode.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().orderIdOrCode()));
        colPaymentMethodQty.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().methodOrQuantity()));
        colItemsCountUnit.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().countOrUnit()));
        colSubtotalUnitPrice.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().subtotalOrPrice()));
        colDiscount.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().discount()));
        colCharge.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().charge()));
        colNetTotal.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getValue().netTotal()));

        colDateDescription.setCellFactory(column -> new TreeTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null ? null : new Tooltip(item));
            }
        });
        colDiscount.setCellFactory(column -> new TreeTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null ? null : new Tooltip(item));
            }
        });
    }

    private void configureLoanCollectionTable() {
        colCollectionTransactionId.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().transactionId()));
        colCollectionLoanId.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().loanId()));
        colCollectionOrderId.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(displayOrUnknown(cell.getValue().orderId())));
        colCollectionCustomer.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatCustomer(cell.getValue())));
        colCollectionDate.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().paymentDate().toString()));
        colCollectionMethod.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().paymentMethod()));
        colCollectionAmount.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(currency(cell.getValue().amount())));
        colCollectionType.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().transactionType()));
    }

    private void loadPayments() {
        Task<LoadedPayments> task = new Task<>() {
            @Override
            protected LoadedPayments call() throws Exception {
                List<PaymentReportLine> lines = paymentBO.loadReportLines();
                List<LoanCollectionRecord> loanCollections = paymentBO.loadLoanCollections();
                return new LoadedPayments(lines, loanCollections);
            }
        };

        task.setOnSucceeded(event -> showPayments(task.getValue()));
        task.setOnFailed(event ->
                showError("Unable to load payment records", task.getException()));
        startTask(task, "payment-record-loader");
    }

    private void showPayments(LoadedPayments loaded) {
        try {
            allOrders = PaymentReportCalculator.groupOrders(loaded.lines(), true);
            allLoanCollections = loaded.loanCollections();
            updatePaymentMethods();
            applyFilters();
        } catch (RuntimeException e) {
            showError("Unable to display payment records", e);
        }
    }

    private void updatePaymentMethods() {
        TreeSet<String> methods = allOrders.stream()
                .flatMap(order -> order.items().stream())
                .map(PaymentReportLine::paymentMethod)
                .filter(method -> method != null && !method.isBlank())
                .map(String::trim)
                .collect(Collectors.toCollection(() -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)));
        allLoanCollections.stream()
                .map(LoanCollectionRecord::paymentMethod)
                .filter(method -> method != null && !method.isBlank()
                        && !"UNKNOWN".equalsIgnoreCase(method))
                .map(String::trim)
                .forEach(methods::add);

        List<String> options = new ArrayList<>();
        options.add("All");
        options.addAll(methods);
        if (allOrders.stream().flatMap(order -> order.items().stream())
                .anyMatch(line -> line.paymentMethod() == null || line.paymentMethod().isBlank())) {
            if (options.stream().noneMatch(option -> "Other".equalsIgnoreCase(option))) {
                options.add("Other");
            }
        }
        if (allLoanCollections.stream().anyMatch(collection ->
                "UNKNOWN".equalsIgnoreCase(collection.paymentMethod()))
                && options.stream().noneMatch(option -> "Other".equalsIgnoreCase(option))) {
            options.add("Other");
        }

        String currentSelection = cmbPaymentMethod.getValue();
        String selection = currentSelection;
        if (currentSelection == null || (!"All".equals(currentSelection)
                && options.stream().noneMatch(option -> option.equalsIgnoreCase(currentSelection)))) {
            selection = "All";
        }
        cmbPaymentMethod.setItems(FXCollections.observableArrayList(options));
        cmbPaymentMethod.setValue(selection);
    }

    private void applyFilters() {
        TreeItem<PaymentTreeRow> invisibleRoot = new TreeItem<>();
        String search = txtSearchDescription.getText() == null
                ? ""
                : txtSearchDescription.getText().trim().toLowerCase(Locale.ROOT);
        String selectedMethod = cmbPaymentMethod.getValue();
        String selectedDate = cmbDateFilter.getValue();
        LocalDate today = LocalDate.now();

        for (PaymentOrderSummary order : allOrders) {
            if (!cbIncludeSuspected.isSelected() && order.suspectedTestRecord()) {
                continue;
            }
            if (!matchesDate(order.date(), selectedDate, today)
                    || !matchesPaymentMethod(order, selectedMethod)) {
                continue;
            }

            boolean orderIdMatches = contains(order.orderId(), search);
            List<PaymentReportLine> visibleItems = order.items().stream()
                    .filter(item -> search.isEmpty()
                            || orderIdMatches
                            || contains(item.code(), search)
                            || contains(item.description(), search))
                    .toList();
            if (!search.isEmpty() && !orderIdMatches && visibleItems.isEmpty()) {
                continue;
            }

            TreeItem<PaymentTreeRow> orderItem = new TreeItem<>(PaymentTreeRow.order(order));
            for (PaymentReportLine line : visibleItems) {
                orderItem.getChildren().add(new TreeItem<>(PaymentTreeRow.item(
                        line, order.suspectedTestRecord())));
            }
            orderItem.setExpanded(!search.isEmpty() && !orderIdMatches);
            invisibleRoot.getChildren().add(orderItem);
        }

        tblPayments.setRoot(invisibleRoot);
        tblPayments.setShowRoot(false);
        tblLoanCollections.setItems(FXCollections.observableArrayList(
                allLoanCollections.stream()
                        .filter(collection -> matchesDate(
                                collection.paymentDate(), selectedDate, today))
                        .filter(collection -> matchesCollectionMethod(collection, selectedMethod))
                        .filter(collection -> matchesCollectionSearch(collection, search))
                        .toList()
        ));
    }

    private boolean matchesCollectionMethod(LoanCollectionRecord collection, String selectedMethod) {
        return selectedMethod == null || "All".equalsIgnoreCase(selectedMethod)
                || collection.paymentMethod().equalsIgnoreCase(selectedMethod)
                || ("Other".equalsIgnoreCase(selectedMethod)
                && "UNKNOWN".equalsIgnoreCase(collection.paymentMethod()));
    }

    private boolean matchesCollectionSearch(LoanCollectionRecord collection, String search) {
        return search.isEmpty()
                || contains(collection.transactionId(), search)
                || contains(collection.loanId(), search)
                || contains(collection.orderId(), search)
                || contains(collection.customerName(), search)
                || contains(collection.customerPhone(), search);
    }

    private boolean matchesPaymentMethod(PaymentOrderSummary order, String selectedMethod) {
        if (selectedMethod == null || "All".equalsIgnoreCase(selectedMethod)) {
            return true;
        }
        return order.items().stream().anyMatch(line -> {
            String method = line.paymentMethod();
            if (method == null || method.isBlank()) {
                return "Other".equalsIgnoreCase(selectedMethod);
            }
            return method.trim().equalsIgnoreCase(selectedMethod);
        });
    }

    private boolean matchesDate(LocalDate date, String filter, LocalDate today) {
        if (date == null || filter == null || "All".equals(filter)) {
            return true;
        }
        return switch (filter) {
            case "Today" -> date.equals(today);
            case "Last 7 Days" -> !date.isBefore(today.minusDays(6)) && !date.isAfter(today);
            case "This Month" -> date.getMonth() == today.getMonth()
                    && date.getYear() == today.getYear();
            case "This Year" -> date.getYear() == today.getYear();
            default -> true;
        };
    }

    private boolean contains(String value, String search) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(search);
    }

    @FXML
    private void txtDescriptionOnKeyReleased(KeyEvent event) {
        applyFilters();
    }

    @FXML
    private void btnSearchOnAction(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void btnResetOnAction(ActionEvent event) {
        txtSearchDescription.clear();
        cmbPaymentMethod.setValue("All");
        cmbDateFilter.setValue("All");
        cbIncludeSuspected.setSelected(true);
        applyFilters();
    }

    @FXML
    private void cmbPaymentMethodOnAction(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void cmbDateFilterOnAction(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void cbIncludeSuspectedOnAction(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void btnEndOfDayOnAction(ActionEvent event) {
        showEndOfDayDialog();
    }

    @FXML
    private void btnFinancialSummaryOnAction(ActionEvent event) {
        navigateTo("/view/FinancialSummary.fxml");
    }

    private void showEndOfDayDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("End-of-Day Summary");
        dialog.setHeaderText("Review financial activity for a selected date");
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        DatePicker datePicker = new DatePicker(LocalDate.now());
        CheckBox includeSuspected = new CheckBox("Include suspected test/dummy records");
        includeSuspected.setSelected(true);
        includeSuspected.setTooltip(new Tooltip(TEST_RECORD_TOOLTIP));
        Button generateButton = new Button("Generate Summary");
        Label status = new Label("Select a date and generate the summary.");
        ListView<String> paymentBreakdown = new ListView<>();
        paymentBreakdown.setPrefHeight(110);
        ListView<String> loanCollectionBreakdown = new ListView<>();
        loanCollectionBreakdown.setPrefHeight(90);

        Map<String, Label> values = new java.util.LinkedHashMap<>();
        GridPane summaryGrid = new GridPane();
        summaryGrid.setHgap(20);
        summaryGrid.setVgap(8);
        addSummaryValue(summaryGrid, values, "Payment Ledger Orders", "orders", 0);
        addSummaryValue(summaryGrid, values, "Payment Sales - Gross", "gross", 1);
        addSummaryValue(summaryGrid, values, "Total Discounts", "discounts", 2);
        addSummaryValue(summaryGrid, values, "Service Charges (payment sales)", "charges", 3);
        addSummaryValue(summaryGrid, values, "Net Income (payment sales only)", "income", 4);
        addSummaryValue(summaryGrid, values, "COGS (payment sales only)", "cogs", 5);
        addSummaryValue(summaryGrid, values, "Gross Profit (payment sales only)", "profit", 6);
        addSummaryValue(summaryGrid, values, "Legacy lines using current cost (estimated)",
                "estimatedCosts", 7);
        addSummaryValue(summaryGrid, values, "Loan Sales (recorded total; separate)", "loanSales", 8);
        addSummaryValue(summaryGrid, values, "Loan Collections (down payments + installments)",
                "loanCollections", 9);

        Label methodHeader = new Label("Payment Method Breakdown");
        methodHeader.setStyle("-fx-font-weight: bold;");
        Label loanMethodHeader = new Label(
                "Recorded Loan Collection Breakdown (not sales income; excludes unclassified opening down payments)"
        );
        loanMethodHeader.setStyle("-fx-font-weight: bold;");
        loanMethodHeader.setWrapText(true);
        Label scopeNote = new Label(
                "Net Income and Gross Profit exclude loan sales. Loan collections are cash receipts, not sales. " +
                        "Net Profit is not calculated because the full expense ledger and loan COGS are unavailable."
        );
        scopeNote.setWrapText(true);
        VBox content = new VBox(12,
                new HBox(12, new Label("Date:"), datePicker, includeSuspected),
                generateButton,
                status,
                scopeNote,
                summaryGrid,
                methodHeader,
                paymentBreakdown,
                loanMethodHeader,
                loanCollectionBreakdown
        );
        content.setPrefWidth(560);
        ScrollPane summaryScroll = new ScrollPane(content);
        summaryScroll.setFitToWidth(true);
        summaryScroll.setPrefViewportHeight(560);
        dialog.getDialogPane().setContent(summaryScroll);

        generateButton.setOnAction(action -> {
            LocalDate selectedDate = datePicker.getValue();
            if (selectedDate == null) {
                status.setText("Choose a valid date.");
                return;
            }

            generateButton.setDisable(true);
            status.setText("Loading records for " + selectedDate + "...");
            boolean includeSuspectedRecords = includeSuspected.isSelected();
            Task<EndOfDaySummary> task = new Task<>() {
                @Override
                protected EndOfDaySummary call() throws Exception {
                    return paymentBO.getEndOfDaySummary(
                            selectedDate,
                            includeSuspectedRecords
                    );
                }
            };
            task.setOnSucceeded(done -> {
                generateButton.setDisable(false);
                showEndOfDaySummary(
                        task.getValue(), values, paymentBreakdown, loanCollectionBreakdown, status);
            });
            task.setOnFailed(failed -> {
                generateButton.setDisable(false);
                status.setText("Summary could not be calculated.");
                showError("End-of-day summary failed", task.getException());
            });
            startTask(task, "end-of-day-summary");
        });

        dialog.show();
    }

    private void addSummaryValue(
            GridPane grid,
            Map<String, Label> values,
            String title,
            String key,
            int row
    ) {
        Label label = new Label(title + ":");
        Label value = new Label("-");
        value.setStyle("-fx-font-weight: bold;");
        grid.addRow(row, label, value);
        values.put(key, value);
    }

    private void showEndOfDaySummary(
            EndOfDaySummary summary,
            Map<String, Label> values,
            ListView<String> paymentBreakdown,
            ListView<String> loanCollectionBreakdown,
            Label status
    ) {
        values.get("orders").setText(Integer.toString(summary.totalOrders()));
        values.get("gross").setText(currency(summary.grossCharges()));
        values.get("discounts").setText(currency(summary.totalDiscounts()));
        values.get("charges").setText(currency(summary.serviceCharges()));
        values.get("income").setText(currency(summary.netIncome()));
        values.get("cogs").setText(currency(summary.totalCogs()));
        values.get("profit").setText(currency(summary.profit()));
        values.get("estimatedCosts").setText(Integer.toString(summary.estimatedCostLineCount()));
        values.get("loanSales").setText(currency(summary.loanSales()));
        values.get("loanCollections").setText(currency(summary.loanCollections()));

        List<String> methods = summary.paymentMethodBreakdown().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> entry.getKey() + ": " + currency(entry.getValue()))
                .toList();
        paymentBreakdown.setItems(FXCollections.observableArrayList(
                methods.isEmpty() ? List.of("No payment records for this date.") : methods
        ));
        List<String> collectionMethods = summary.loanCollectionMethodBreakdown().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> entry.getKey() + ": " + currency(entry.getValue()))
                .toList();
        loanCollectionBreakdown.setItems(FXCollections.observableArrayList(
                collectionMethods.isEmpty() ? List.of("No recorded loan collections") : collectionMethods
        ));
        status.setText(summary.estimatedCostLineCount() == 0
                ? "Summary for " + summary.date() + " loaded using sale-time cost snapshots."
                : "Summary for " + summary.date() + " loaded; legacy COGS estimates use current item costs.");
    }

    @FXML
    private void btnBackOnAction(ActionEvent event) {
    }

    private void navigateTo(String resource) {
        try {
            Parent page = FXMLLoader.load(getClass().getResource(resource));
            PaymentViewNavigation.showPage(root, page);
        } catch (IOException e) {
            showError("Unable to open Financial Summary", e);
        } catch (IllegalStateException e) {
            showError("Unable to open Financial Summary", e);
        }
    }

    private void showError(String title, Throwable error) {
        showError(title, error == null || error.getMessage() == null
                ? "Unknown error"
                : error.getMessage());
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.show();
    }

    private void startTask(Task<?> task, String threadName) {
        Thread thread = new Thread(task, threadName);
        thread.setDaemon(true);
        thread.start();
    }

    private static String formatQuantity(PaymentReportLine line) {
        if ("oil".equalsIgnoreCase(line.category() == null ? "" : line.category().trim())
                && line.quantity() % 1000 == 0) {
            return BigDecimal.valueOf(line.quantity())
                    .divide(BigDecimal.valueOf(1000))
                    .stripTrailingZeros()
                    .toPlainString();
        }
        return Integer.toString(line.quantity());
    }

    private static String formatUnit(PaymentReportLine line) {
        if ("oil".equalsIgnoreCase(line.category() == null ? "" : line.category().trim())) {
            return line.quantity() % 1000 == 0 ? "L" : "mL";
        }
        return "pcs";
    }

    private static String formatDiscount(PaymentReportLine line) {
        BigDecimal amount = line.discount() == null
                ? BigDecimal.ZERO
                : PaymentReportCalculator.money(line.discount());
        if (amount.signum() <= 0) {
            return "-";
        }

        String type = line.discountType();
        BigDecimal value = line.discountValue();
        String label;
        if (type != null && type.contains("Percentage")) {
            label = value == null
                    ? "Percentage"
                    : value.stripTrailingZeros().toPlainString() + "%";
        } else if (type != null && type.contains("Fixed")) {
            label = value == null ? "Fixed" : "Fixed " + currency(value);
        } else {
            label = "Discount";
        }
        return label + " (-" + currency(amount) + ")";
    }

    private static String currency(BigDecimal amount) {
        return "Rs. " + String.format(
                Locale.US,
                "%,.2f",
                PaymentReportCalculator.money(amount)
        );
    }

    private static String displayOrUnknown(String value) {
        return value == null || value.isBlank() ? "Not recorded" : value;
    }

    private static String formatCustomer(LoanCollectionRecord collection) {
        String customer = displayOrUnknown(collection.customerName());
        String phone = displayOrUnknown(collection.customerPhone());
        return "Not recorded".equals(phone) ? customer : customer + " (" + phone + ")";
    }

    private record LoadedPayments(
            List<PaymentReportLine> lines,
            List<LoanCollectionRecord> loanCollections
    ) {
    }

    private static final class PaymentTreeRow {
        private final PaymentOrderSummary order;
        private final PaymentReportLine item;
        private final boolean suspectedTestRecord;

        private PaymentTreeRow(
                PaymentOrderSummary order,
                PaymentReportLine item,
                boolean suspectedTestRecord
        ) {
            this.order = order;
            this.item = item;
            this.suspectedTestRecord = suspectedTestRecord;
        }

        private static PaymentTreeRow order(PaymentOrderSummary order) {
            return new PaymentTreeRow(order, null, order.suspectedTestRecord());
        }

        private static PaymentTreeRow item(PaymentReportLine item, boolean suspectedTestRecord) {
            return new PaymentTreeRow(null, item, suspectedTestRecord);
        }

        private boolean isOrder() {
            return order != null;
        }

        private boolean suspectedTestRecord() {
            return suspectedTestRecord;
        }

        private String dateOrDescription() {
            return isOrder() ? order.date().toString() : item.description();
        }

        private String orderIdOrCode() {
            return isOrder() ? order.orderId() : item.code();
        }

        private String methodOrQuantity() {
            if (isOrder()) {
                return order.paymentMethod()
                        + (order.suspectedTestRecord() ? " [SUSPECTED TEST]" : "");
            }
            return formatQuantity(item);
        }

        private String countOrUnit() {
            return isOrder() ? Integer.toString(order.itemCount()) : formatUnit(item);
        }

        private String subtotalOrPrice() {
            return isOrder() ? currency(order.subtotal()) : currency(item.unitPrice());
        }

        private String discount() {
            return isOrder()
                    ? currency(order.discount())
                    : formatDiscount(item);
        }

        private String charge() {
            return isOrder() ? currency(order.serviceCharge()) : "";
        }

        private String netTotal() {
            if (isOrder()) {
                return currency(order.netTotal());
            }
            BigDecimal discountAmount = item.discount() == null
                    ? BigDecimal.ZERO
                    : PaymentReportCalculator.money(item.discount());
            return currency(PaymentReportCalculator.money(item.grossTotal().subtract(discountAmount)));
        }
    }
}
