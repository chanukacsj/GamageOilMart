package lk.ijse.AutoCareCenter.controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import lk.ijse.AutoCareCenter.Util.FinancialSummaryCalculator;
import lk.ijse.AutoCareCenter.Util.PaymentReportCalculator;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.PaymentBO;
import lk.ijse.AutoCareCenter.model.report.FinancialSummary;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Locale;

public class FinancialSummaryController {
    private static final String COST_BASIS_TOOLTIP =
            "COGS uses the unit-cost snapshot saved at sale where available. " +
                    "Legacy payment rows without a snapshot use the current item cost.";

    @FXML private AnchorPane root;
    @FXML private Label lblStockCost;
    @FXML private Label lblStockValue;
    @FXML private Label lblDailyProfit;
    @FXML private Label lblMonthlyProfit;
    @FXML private Label lblYearlyProfit;
    @FXML private Label lblDailyIncome;
    @FXML private Label lblMonthlyIncome;
    @FXML private Label lblYearlyIncome;
    @FXML private Label lblDailyLoanSales;
    @FXML private Label lblMonthlyLoanSales;
    @FXML private Label lblYearlyLoanSales;
    @FXML private Label lblDailyLoanCollections;
    @FXML private Label lblMonthlyLoanCollections;
    @FXML private Label lblYearlyLoanCollections;
    @FXML private Label lblOtherIncome;
    @FXML private Label lblSummaryStatus;

    private final PaymentBO paymentBO =
            (PaymentBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.PAYMENT);

    public void initialize() {
        lblDailyProfit.setTooltip(new javafx.scene.control.Tooltip(COST_BASIS_TOOLTIP));
        lblMonthlyProfit.setTooltip(new javafx.scene.control.Tooltip(COST_BASIS_TOOLTIP));
        lblYearlyProfit.setTooltip(new javafx.scene.control.Tooltip(COST_BASIS_TOOLTIP));
        loadSummary();
    }

    private void loadSummary() {
        Task<SummaryData> task = new Task<>() {
            @Override
            protected SummaryData call() throws Exception {
                FinancialSummary summary = FinancialSummaryCalculator.summarize(
                        paymentBO.loadReportLines(),
                        paymentBO.loadLoanFinancialActivity(),
                        java.time.LocalDate.now()
                );
                BigDecimal stockCost = null;
                String stockCostError = null;
                try {
                    stockCost = paymentBO.getTotalStockCost();
                } catch (Exception e) {
                    stockCostError = errorMessage(e);
                }
                return new SummaryData(summary, stockCost, stockCostError);
            }
        };
        task.setOnSucceeded(event -> showSummary(task.getValue()));
        task.setOnFailed(event -> {
            lblSummaryStatus.setText("Financial summary could not be loaded: "
                    + errorMessage(task.getException()));
        });
        Thread thread = new Thread(task, "financial-summary-loader");
        thread.setDaemon(true);
        thread.start();
    }

    private void showSummary(SummaryData data) {
        FinancialSummary summary = data.summary();
        lblStockCost.setText(data.stockCost() == null
                ? "Unavailable"
                : currency(data.stockCost()));
        lblStockValue.setText("Unavailable — no existing stock-value calculation");
        lblOtherIncome.setText("Not tracked in existing records");

        lblDailyIncome.setText(currency(summary.dailyNetIncome()));
        lblMonthlyIncome.setText(currency(summary.monthlyNetIncome()));
        lblYearlyIncome.setText(currency(summary.yearlyNetIncome()));
        lblDailyLoanSales.setText(currency(summary.dailyLoans().loanSales()));
        lblMonthlyLoanSales.setText(currency(summary.monthlyLoans().loanSales()));
        lblYearlyLoanSales.setText(currency(summary.yearlyLoans().loanSales()));
        lblDailyLoanCollections.setText(currency(summary.dailyLoans().totalCollections()));
        lblMonthlyLoanCollections.setText(currency(summary.monthlyLoans().totalCollections()));
        lblYearlyLoanCollections.setText(currency(summary.yearlyLoans().totalCollections()));

        if (summary.grossProfitError() == null) {
            lblDailyProfit.setText(currency(summary.dailyGrossProfit()));
            lblMonthlyProfit.setText(currency(summary.monthlyGrossProfit()));
            lblYearlyProfit.setText(currency(summary.yearlyGrossProfit()));
            String stockStatus = data.stockCostError() == null
                    ? ""
                    : " Stock cost unavailable: " + data.stockCostError() + ".";
            lblSummaryStatus.setText("Figures through today. Loan sales and loan collections are " +
                    "reported separately from payment-ledger income and gross profit." + stockStatus);
        } else {
            lblDailyProfit.setText("Unavailable");
            lblMonthlyProfit.setText("Unavailable");
            lblYearlyProfit.setText("Unavailable");
            lblSummaryStatus.setText("Gross profit could not be calculated: " +
                    summary.grossProfitError());
        }
    }

    @FXML
    private void btnBackOnAction() {
        try {
            Parent paymentsPage = FXMLLoader.load(
                    getClass().getResource("/view/AllPay.fxml")
            );
            PaymentViewNavigation.showPage(root, paymentsPage);
        } catch (IOException e) {
            lblSummaryStatus.setText("Could not return to Payments: " + errorMessage(e));
        } catch (IllegalStateException e) {
            lblSummaryStatus.setText("Could not return to Payments: " + errorMessage(e));
        }
    }

    private static String currency(BigDecimal amount) {
        return "LKR " + String.format(
                Locale.US,
                "%,.2f",
                PaymentReportCalculator.money(amount)
        );
    }

    private static String errorMessage(Throwable error) {
        return error == null || error.getMessage() == null
                ? "Unknown error"
                : error.getMessage();
    }

    private record SummaryData(
            FinancialSummary summary,
            BigDecimal stockCost,
            String stockCostError
    ) {
    }
}
