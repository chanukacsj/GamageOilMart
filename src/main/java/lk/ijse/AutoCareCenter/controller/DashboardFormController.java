package lk.ijse.AutoCareCenter.controller;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.text.Text;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.util.Optional;
import javafx.scene.layout.VBox;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.Window;
import lk.ijse.AutoCareCenter.Util.GoogleDriveBackupManager;
import lk.ijse.AutoCareCenter.dao.custom.Impl.*;
import lk.ijse.AutoCareCenter.db.DbConnection;
import javafx.util.Duration;
import lk.ijse.AutoCareCenter.Util.UserSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DashboardFormController {
    public Button backupButton;
    @FXML
    private TableColumn<?, ?> colDescription;

    @FXML
    private BarChart<String, Number> incomeChart;

    @FXML
    private TableColumn<?, ?> colEmployeeId;

    @FXML
    private TableColumn<?, ?> colEndTime;

    @FXML
    private TableColumn<?, ?> colRepId;

    @FXML
    private TableColumn<?, ?> colStart;

    @FXML
    private TableColumn<?, ?> colVehicleId;
    @FXML
    public AnchorPane dashPane;
    @FXML
    public AnchorPane rootNode;
    @FXML
    private Label lblTodayIncome;

    @FXML
    private Label lblMonthlyIncome;

    @FXML
    private Label lblYearlyIncome;

    @FXML
    public Label lblCustomerCount;

    @FXML
    private Label lblBookingCount;

    @FXML
    private AnchorPane dashboardContent;

    @FXML
    private Text txtDashboardTitle;

    @FXML
    private Button btnProducts;
    @FXML
    private Button btnSupplier;
    @FXML
    private Button btnAllPayments;
    @FXML
    private Button btnCommission;
    @FXML
    private Button btnCashiers;
    @FXML
    private Button btnBackup;
    @FXML
    private Button btnRestore;

    @FXML
    private Label lblMaterialCount;

    @FXML
    private Label lblOrdersCount;


    @FXML
    private Label lblTime;

    private int customerCount;
    private int bookingCount;
    private int materialCount;
    private int ordersCount;


    public void initialize() {

        initClock();
        setupRoleAccess();

        String role = UserSession.getRole();

        if (!"CASHIER".equalsIgnoreCase(role)) {

            NumberAxis yAxis = (NumberAxis) incomeChart.getYAxis();
            yAxis.setAutoRanging(true);
            yAxis.setForceZeroInRange(true);

            loadMonthlyIncome();
            loadSummaryCards();

            javafx.application.Platform.runLater(() -> {
                loadMonthlyIncome();
            });
        }
    }

    private void initClock() {
        Timeline clock = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd        HH:mm:ss");
            lblTime.setText(LocalDateTime.now().format(formatter));
        }), new KeyFrame(Duration.seconds(1)));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
    }

    private void loadSummaryCards() {
        String todaySql = "SELECT SUM((unitPrice*qty)+service_charge-discount) FROM payment WHERE DATE(date)=CURDATE()";
        String monthSql = "SELECT SUM((unitPrice*qty)+service_charge-discount) FROM payment WHERE DATE_FORMAT(date, '%Y-%m')=DATE_FORMAT(CURDATE(), '%Y-%m')";
        String yearSql = "SELECT SUM((unitPrice*qty)+service_charge-discount) FROM payment WHERE YEAR(date)=YEAR(CURDATE())";

        try {
            Connection con = DbConnection.getInstance().getConnection();

            double today = 0;
            try (PreparedStatement pst1 = con.prepareStatement(todaySql);
                 ResultSet rs1 = pst1.executeQuery()) {
                if (rs1.next()) today = rs1.getDouble(1);
            }

            double month = 0;
            try (PreparedStatement pst2 = con.prepareStatement(monthSql);
                 ResultSet rs2 = pst2.executeQuery()) {
                if (rs2.next()) month = rs2.getDouble(1);
            }

            double year = 0;
            try (PreparedStatement pst3 = con.prepareStatement(yearSql);
                 ResultSet rs3 = pst3.executeQuery()) {
                if (rs3.next()) year = rs3.getDouble(1);
            }

            lblTodayIncome.setText("Rs. " + String.format("%.2f", today));
            lblMonthlyIncome.setText("Rs. " + String.format("%.2f", month));
            lblYearlyIncome.setText("Rs. " + String.format("%.2f", year));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private void setupRoleAccess() {

        String role = UserSession.getRole();

        if ("CASHIER".equalsIgnoreCase(role)) {

            // Change title
            txtDashboardTitle.setText("Gamage Oil Mart - Cashier");

            // =========================
            // Hide ADMIN menu items
            // =========================
            hideNode(btnProducts);
            hideNode(btnSupplier);
            hideNode(btnAllPayments);
            hideNode(btnCommission);
            hideNode(btnCashiers);

            // Backup / Restore are admin only
            hideNode(btnBackup);
            hideNode(btnRestore);

            // =========================
            // Cashier Home Screen
            // =========================
            showCashierHome();
        } else {

            // ADMIN
            txtDashboardTitle.setText("Gamage Oil Mart - Admin");
        }
    }
    private void hideNode(javafx.scene.Node node) {
        if (node != null) {
            node.setVisible(false);
            node.setManaged(false);
        }
    }

    private void showCashierHome() {

        dashboardContent.getChildren().clear();

        // ================= MAIN CONTAINER =================
        VBox mainBox = new VBox(25);
        mainBox.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        mainBox.setStyle("-fx-padding: 70 60 40 60;");

        // ================= WELCOME =================
        Label title = new Label("Cashier Dashboard");
        title.setStyle(
                "-fx-font-size: 34px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f8fafc;"
        );

        Label welcome = new Label("Welcome to Gamage Oil Mart");
        welcome.setStyle(
                "-fx-font-size: 17px;" +
                        "-fx-text-fill: #94a3b8;"
        );


        // ================= MAIN CARD =================
        VBox paymentCard = new VBox(18);
        paymentCard.setAlignment(javafx.geometry.Pos.CENTER);
        paymentCard.setMaxWidth(650);
        paymentCard.setPrefHeight(230);

        paymentCard.setStyle(
                "-fx-background-color: #111c33;" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: #263754;" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1;" +
                        "-fx-padding: 30;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.30), 18, 0, 0, 5);"
        );

        Label paymentIcon = new Label("💳");
        paymentIcon.setStyle("-fx-font-size: 38px;");

        Label paymentTitle = new Label("Create New Payment");
        paymentTitle.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );

        Label paymentDescription =
                new Label("Create customer orders, add products and process payments.");

        paymentDescription.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #94a3b8;"
        );


        Button paymentButton = new Button("New Payment");

        paymentButton.setPrefWidth(230);
        paymentButton.setPrefHeight(48);

        paymentButton.setStyle(
                "-fx-background-color: #10b981;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 9;" +
                        "-fx-cursor: hand;"
        );

        paymentButton.setOnAction(event -> {
            try {
                setUi("orders_form.fxml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        paymentCard.getChildren().addAll(
                paymentIcon,
                paymentTitle,
                paymentDescription,
                paymentButton
        );


        // ================= QUICK ACTION TITLE =================
        Label quickTitle = new Label("Quick Actions");

        quickTitle.setMaxWidth(650);
        quickTitle.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #e2e8f0;"
        );


        // ================= QUICK ACTION BUTTONS =================
        javafx.scene.layout.HBox quickActions =
                new javafx.scene.layout.HBox(15);

        quickActions.setAlignment(javafx.geometry.Pos.CENTER);


        // -------- Loan Payment --------
        Button loanButton = new Button("💰  Loan Payments");

        loanButton.setPrefWidth(200);
        loanButton.setPrefHeight(55);

        loanButton.setStyle(
                "-fx-background-color: #1e293b;" +
                        "-fx-border-color: #334155;" +
                        "-fx-border-radius: 9;" +
                        "-fx-background-radius: 9;" +
                        "-fx-text-fill: #e2e8f0;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-cursor: hand;"
        );

        loanButton.setOnAction(event -> {
            try {
                setUi("LoanPaymentForm.fxml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        });


        // -------- Cheques --------
        Button chequeButton = new Button("🧾  Cheques");

        chequeButton.setPrefWidth(200);
        chequeButton.setPrefHeight(55);

        chequeButton.setStyle(
                "-fx-background-color: #1e293b;" +
                        "-fx-border-color: #334155;" +
                        "-fx-border-radius: 9;" +
                        "-fx-background-radius: 9;" +
                        "-fx-text-fill: #e2e8f0;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-cursor: hand;"
        );

        chequeButton.setOnAction(event -> {
            try {
                setUi("cheque_form.fxml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        });


        // -------- Payment --------
        Button orderButton = new Button("💳  Payment");

        orderButton.setPrefWidth(200);
        orderButton.setPrefHeight(55);

        orderButton.setStyle(
                "-fx-background-color: #1e293b;" +
                        "-fx-border-color: #334155;" +
                        "-fx-border-radius: 9;" +
                        "-fx-background-radius: 9;" +
                        "-fx-text-fill: #e2e8f0;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-cursor: hand;"
        );

        orderButton.setOnAction(event -> {
            try {
                setUi("orders_form.fxml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        });


        quickActions.getChildren().addAll(
                orderButton,
                loanButton,
                chequeButton
        );


        // ================= INFO =================
        Label info = new Label(
                "Cashier Access  •  Payments  •  Loan Payments  •  Cheques"
        );

        info.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #64748b;"
        );


        // ================= ADD EVERYTHING =================
        mainBox.getChildren().addAll(
                title,
                welcome,
                paymentCard,
                quickTitle,
                quickActions,
                info
        );

        dashboardContent.getChildren().add(mainBox);

        AnchorPane.setTopAnchor(mainBox, 0.0);
        AnchorPane.setBottomAnchor(mainBox, 0.0);
        AnchorPane.setLeftAnchor(mainBox, 0.0);
        AnchorPane.setRightAnchor(mainBox, 0.0);
    }

    private void setOrdersCount(int ordersCount) {

        lblOrdersCount.setText(String.valueOf(ordersCount));
    }

    private void setMaterialCount(int materialCount) {

        lblMaterialCount.setText(String.valueOf(materialCount));
    }


    private int getOrdersCount() throws SQLException {
        OrderDAOImpl orderDAO = new OrderDAOImpl();
        int orderCount = 0;
        try {
            orderCount = orderDAO.getOrderCount();
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
        return orderCount;
    }

    private int getMaterialCount() throws SQLException {
        int materialsCount = 0;

        MaterialDAOImpl materialDAO = new MaterialDAOImpl();
        try {
            materialsCount = materialDAO.getMaterialCount();
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
        return materialsCount;
    }

    private void setUi(String fileName) throws IOException {

        Parent root = FXMLLoader.load(
                getClass().getResource("/view/" + fileName)
        );

        ScrollPane scrollPane = new ScrollPane();

        scrollPane.setContent(root);

        // Child FXML available width + height දෙකටම stretch කරන්න
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        // Remove white ScrollPane background
        scrollPane.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background: transparent;" +
                        "-fx-border-color: transparent;"
        );

        dashPane.getChildren().setAll(scrollPane);

        // ScrollPane itself fills entire dashPane
        AnchorPane.setTopAnchor(scrollPane, 0.0);
        AnchorPane.setBottomAnchor(scrollPane, 0.0);
        AnchorPane.setLeftAnchor(scrollPane, 0.0);
        AnchorPane.setRightAnchor(scrollPane, 0.0);
    }

    public void btnAllCheque() throws IOException {
        setUi("cheque_form.fxml");
    }

    @FXML
    void btnCashiersOnAction(ActionEvent event) {
        try {
            setUi("CashierForm.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void btnOrdersOnAction() throws IOException {
        setUi("orders_form.fxml");
    }

    public void btnSupplierOnAction() throws IOException {
        setUi("supplier_form.fxml");
    }

    public void btnMaterialsOnAction() throws IOException {
        setUi("material_form.fxml");
    }

    @FXML
    public void exit(ActionEvent actionEvent) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/login_form.fxml")
        );

        Parent loginRoot = loader.load();

        Stage stage = (Stage) rootNode.getScene().getWindow();

        // Keep the SAME Scene and SAME Stage
        Scene currentScene = stage.getScene();
        currentScene.setRoot(loginRoot);

        stage.setTitle("Gamage Oil Mart");

        // Keep window maximized
        stage.setMaximized(true);
    }

    @FXML
    public void btnHomeOnAction(ActionEvent actionEvent) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/dashboard_form.fxml")
        );

        Parent dashboardRoot = loader.load();

        Stage stage = (Stage) rootNode.getScene().getWindow();

        // Keep the SAME Scene and SAME Stage
        Scene currentScene = stage.getScene();
        currentScene.setRoot(dashboardRoot);

        stage.setTitle("Gamage Oil Mart - Dashboard");

        // Do not create another Scene
        stage.setMaximized(true);
    }

    public void btnAllPayOnAction(ActionEvent actionEvent) throws IOException {
        setUi("AllPay.fxml");
    }

    public void btnLoanOnAction(ActionEvent actionEvent) throws IOException {
        setUi("LoanPaymentForm.fxml");
    }

    private void loadMonthlyIncome() {
        incomeChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Monthly Income");

        String sql = "SELECT DATE_FORMAT(date, '%Y-%m') AS month, SUM(total) AS income FROM payment GROUP BY month ORDER BY month";

        try (Connection con = DbConnection.getInstance().getConnection();
             PreparedStatement pstm = con.prepareStatement(sql);
             ResultSet rst = pstm.executeQuery()) {

            while (rst.next()) {
                String month = rst.getString("month");
                double income = rst.getDouble("income");
                series.getData().add(new XYChart.Data<>(month, income));
            }
            incomeChart.getData().add(series);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void daily() {
        incomeChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Daily Income");

        String sql = "SELECT DATE_FORMAT(date, '%Y-%m-%d') AS month, SUM(total) AS income FROM payment GROUP BY month ORDER BY month";

        try (Connection con = DbConnection.getInstance().getConnection();
             PreparedStatement pstm = con.prepareStatement(sql);
             ResultSet rst = pstm.executeQuery()) {

            while (rst.next()) {
                String month = rst.getString("month");
                double income = rst.getDouble("income");
                series.getData().add(new XYChart.Data<>(month, income));
            }
            incomeChart.getData().add(series);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void yearly() {
        incomeChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Yearly Income");

        String sql = "SELECT YEAR(date) AS month, SUM(total) AS income FROM payment GROUP BY month ORDER BY month";

        try (Connection con = DbConnection.getInstance().getConnection();
             PreparedStatement pstm = con.prepareStatement(sql);
             ResultSet rst = pstm.executeQuery()) {

            while (rst.next()) {
                String month = rst.getString("month");
                double income = rst.getDouble("income");
                series.getData().add(new XYChart.Data<>(month, income));
            }
            incomeChart.getData().add(series);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void loadMonthly() {
        loadMonthlyIncome();
    }


    public void loadDaily(ActionEvent actionEvent) {
        daily();
    }

    public void loadYearly(ActionEvent actionEvent) {
        yearly();
    }

    public void btnCommission(ActionEvent actionEvent) throws IOException {
        setUi("customer_form.fxml");
    }

    @FXML
    private void handleBackupButton(ActionEvent event) {
        Window window = backupButton.getScene().getWindow();
        DatabaseBackup.takeBackup(window);
    }

    @FXML
    private void handleRestoreButton(ActionEvent event) {
        Window window = ((javafx.scene.Node) event.getSource()).getScene().getWindow();
        DatabaseRestore.restoreBackup(window);
    }

    @FXML
    void btnBackupOnAction(ActionEvent event) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Backup");
        alert.setHeaderText("Create Database Backup?");
        alert.setContentText("Are you sure you want to backup the database to Google Drive?");

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            new Thread(() -> {
                GoogleDriveBackupManager.uploadDatabaseBackupToDrive();
            }).start();
        }
    }

    @FXML
    void btnRestoreOnAction(ActionEvent event) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Restore");
        alert.setHeaderText("Restore Database?");
        alert.setContentText(
                "Are you sure you want to restore the latest backup from Google Drive? " +
                        "Current database data may be replaced."
        );

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            new Thread(() -> {
                GoogleDriveBackupManager.restoreLatestBackupFromDrive();
            }).start();
        }
    }
}
