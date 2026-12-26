package lk.ijse.AutoCareCenter.controller;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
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
        loadMonthlyIncome();
        initClock();
        loadSummaryCards();
//        try {
//            customerCount = getCustomerCount();
//            ordersCount = getOrdersCount();
//            bookingCount = getBookingCount();
//            materialCount = getMaterialCount();
//
//        } catch (SQLException e) {
//            throw new RuntimeException(e);
//        }
//        setCustomerCount(customerCount);
//        setOrdersCount(ordersCount);
//        setBookingCount(bookingCount);
//        setMaterialCount(materialCount);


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
            materialsCount =  materialDAO.getMaterialCount();
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
        return materialsCount;
    }

    private void setUi(String fileName) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/view/" + fileName));
        Pane root = fxmlLoader.load();
        try {
            ScrollPane scrollPane = new ScrollPane(root);
            scrollPane.setFitToWidth(true);
            scrollPane.setPannable(true);
            AnchorPane.setTopAnchor(scrollPane, 0.0);
            AnchorPane.setBottomAnchor(scrollPane, 0.0);
            AnchorPane.setLeftAnchor(scrollPane, 0.0);
            AnchorPane.setRightAnchor(scrollPane, 0.0);
            dashPane.getChildren().clear();
            dashPane.getChildren().setAll(scrollPane);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void btnAllCheque() throws IOException {
        setUi("cheque_form.fxml");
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
    public void exit(ActionEvent actionEvent) throws IOException {

        AnchorPane rootNode = FXMLLoader.load(this.getClass().getResource("/view/login_form.fxml"));

        Stage stage = (Stage) this.rootNode.getScene().getWindow();
        boolean wasMaximized = stage.isMaximized();
        Scene scene = new Scene(rootNode);
        stage.setScene(scene);
        stage.setTitle("Login Form");
        stage.setMaximized(wasMaximized);
    }

    public void btnHomeOnAction(ActionEvent actionEvent) throws IOException {
        AnchorPane rootNode = FXMLLoader.load(this.getClass().getResource("/view/dashboard_form.fxml"));

        Stage stage = (Stage) this.rootNode.getScene().getWindow();
        boolean wasMaximized = stage.isMaximized();
        Scene scene = new Scene(rootNode);
        stage.setScene(scene);
        stage.setTitle("Gamage Oil Mart");
        stage.setMaximized(wasMaximized);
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
        // Background Thread එකක Run කිරීම මඟින් UI එක Freeze වීම වළකාගත හැක
        new Thread(() -> {
            GoogleDriveBackupManager.uploadDatabaseBackupToDrive();
        }).start();
    }

    // Restore Button එක Click කළ විට
    @FXML
    void btnRestoreOnAction(ActionEvent event) {
        // Background Thread එකක Run කිරීම
        new Thread(() -> {
            GoogleDriveBackupManager.restoreLatestBackupFromDrive();
        }).start();
    }
}
