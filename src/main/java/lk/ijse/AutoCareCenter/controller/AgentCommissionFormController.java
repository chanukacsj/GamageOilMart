package lk.ijse.AutoCareCenter.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import com.jfoenix.controls.JFXTextField;
import lk.ijse.AutoCareCenter.bo.custom.AgentCommissionBO;
import lk.ijse.AutoCareCenter.bo.custom.impl.AgentCommissionBOImpl;
import lk.ijse.AutoCareCenter.model.AgentCommissionDTO;
import lk.ijse.AutoCareCenter.model.tm.AgentCommissionTm;

import java.time.LocalDate;
import java.util.List;

public class AgentCommissionFormController {

    @FXML
    private JFXTextField txtOrderId;

    @FXML
    private JFXTextField txtAgentName;

    @FXML
    private JFXTextField txtCommissionRate;

    @FXML
    private JFXTextField txtOrderTotal;

    @FXML
    private JFXTextField txtCommissionAmount;

    @FXML
    private TableView<AgentCommissionTm> tblCommission;

    @FXML
    private TableColumn<AgentCommissionTm, String> colId;
    @FXML
    private TableColumn<AgentCommissionTm, String> colOrderId;
    @FXML
    private TableColumn<AgentCommissionTm, String> colAgent;
    @FXML
    private TableColumn<AgentCommissionTm, Double> colRate;
    @FXML
    private TableColumn<AgentCommissionTm, Double> colAmount;
    @FXML
    private TableColumn<AgentCommissionTm, String> colDate;
    @FXML
    private TableColumn<AgentCommissionTm, String> colPaid;
    @FXML
    private TableColumn<AgentCommissionTm, String> colRemaining;


    private final AgentCommissionBO commissionBO = new AgentCommissionBOImpl();

    // ================= INIT =================
    @FXML
    public void initialize() {
        setCellValues();
        loadAllCommissions();
    }

    private void setCellValues() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colAgent.setCellValueFactory(new PropertyValueFactory<>("agentName"));
        colRate.setCellValueFactory(new PropertyValueFactory<>("commissionRate"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("commissionAmount"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("createdDate"));
        colPaid.setCellValueFactory(new PropertyValueFactory<>("paidAmount"));
        colRemaining.setCellValueFactory(new PropertyValueFactory<>("remaining"));

    }

    // ================= SAVE =================
    @FXML
    void btnSaveCommissionOnAction(ActionEvent event) {

        if (!validateForm()) return;

        try {
            String id = generateId();

            double rate = Double.parseDouble(txtCommissionRate.getText());
            double total = Double.parseDouble(txtOrderTotal.getText());
            double amount = total * rate / 100;

            AgentCommissionDTO dto = new AgentCommissionDTO(
                    id,
                    txtOrderId.getText(),
                    txtAgentName.getText(),
                    rate,
                    amount,
                    total,
                    0,
                    LocalDate.now().toString()
            );

            boolean saved = commissionBO.saveCommission(dto);

            if (saved) {
                new Alert(Alert.AlertType.INFORMATION, "Commission saved successfully!").show();
                loadAllCommissions();
                clearFields();
            } else {
                new Alert(Alert.AlertType.ERROR, "Failed to save commission").show();
            }

        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    // ================= CALCULATE =================
    @FXML
    void txtCommissionRateOnKeyReleased() {
        if (txtCommissionRate.getText().isEmpty() || txtOrderTotal.getText().isEmpty()) {
            txtCommissionAmount.clear();
            return;
        }

        try {
            double rate = Double.parseDouble(txtCommissionRate.getText());
            double total = Double.parseDouble(txtOrderTotal.getText());
            double amount = total * rate / 100;
            txtCommissionAmount.setText(String.format("%.2f", amount));
        } catch (NumberFormatException ignored) {}
    }

    // ================= LOAD TABLE =================
    private void loadAllCommissions() {
        try {
            List<AgentCommissionDTO> list = commissionBO.getAll();
            ObservableList<AgentCommissionTm> obList = FXCollections.observableArrayList();

            for (AgentCommissionDTO dto : list) {
                obList.add(new AgentCommissionTm(
                        dto.getId(),
                        dto.getOrderId(),
                        dto.getAgentName(),
                        dto.getCommissionRate(),
                        dto.getCommissionAmount(),
                        dto.getOrderTotal(),
                        dto.getPaidAmount(),
                        dto.getCreatedDate()
                ));
            }

            tblCommission.setItems(obList);

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to load commissions!").show();
        }
    }

    // ================= VALIDATION =================
    private boolean validateForm() {

        if (txtOrderId.getText().isEmpty()) {
            alert("Order ID required");
            return false;
        }

        if (txtAgentName.getText().isEmpty()) {
            alert("Agent name required");
            return false;
        }

        if (!txtCommissionRate.getText().matches("\\d+(\\.\\d+)?")) {
            alert("Invalid commission rate");
            return false;
        }

        if (!txtOrderTotal.getText().matches("\\d+(\\.\\d+)?")) {
            alert("Invalid order total");
            return false;
        }

        return true;
    }

    private void alert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).show();
    }

    // ================= UTIL =================
    private String generateId() {
        return "AC" + System.currentTimeMillis();
    }

    private void clearFields() {

    }

    // ================= TOTAL COMMISSION =================
    @FXML
    private void showTotalCommission() {
        try {
            String agent = txtAgentName.getText().trim();
            if (agent.isEmpty()) {
                alert("Enter Agent Name first!");
                return;
            }

            double total = commissionBO.getTotalCommission(agent);
            new Alert(Alert.AlertType.INFORMATION, "Total commission for " + agent + " is: " + total).show();

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).show();
        }
    }
    @FXML
    private void showRemainingCommission() {
        try {
            String agent = txtAgentName.getText().trim();
            if (agent.isEmpty()) {
                alert("Enter Agent Name first!");
                return;
            }

            double total = commissionBO.getTotalCommission(agent);
            double paid = commissionBO.getTotalPaid(agent);
            double remaining = total - paid;

            new Alert(Alert.AlertType.INFORMATION, "Remaining commission for " + agent + " is: " + remaining).show();

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).show();
        }
    }


    // ================= PAY COMMISSION =================
    @FXML
    private void payCommission() {
        try {
            String agent = txtAgentName.getText().trim();
            if (agent.isEmpty()) {
                alert("Enter Agent Name first!");
                return;
            }

            double amountToPay = Double.parseDouble(txtCommissionAmount.getText());

            boolean paid = commissionBO.payCommission(agent, amountToPay);
            if (paid) {
                new Alert(Alert.AlertType.INFORMATION, "Commission for " + agent + " has been paid!").show();
                loadAllCommissions();
                clearFields();
            } else {
                new Alert(Alert.AlertType.WARNING, "No sufficient commission to pay for " + agent).show();
            }

        } catch (NumberFormatException e) {
            alert("Enter a valid commission amount to pay!");
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).show();
        }
    }

}
