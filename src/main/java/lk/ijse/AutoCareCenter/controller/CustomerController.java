package lk.ijse.AutoCareCenter.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.AutoCareCenter.bo.BOFactory;
import lk.ijse.AutoCareCenter.bo.custom.CustomerBO;
import lk.ijse.AutoCareCenter.entity.Customer;
import lk.ijse.AutoCareCenter.model.CustomerDTO;
import lk.ijse.AutoCareCenter.model.tm.CustomerTm;

import java.util.List;

public class CustomerController {

    @FXML
    private TextField txtCustomerId;

    @FXML
    private TextField txtCustomerName;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtAddress;

    @FXML
    private TableView<CustomerTm> tblCustomers;

    @FXML
    private TableColumn<CustomerTm,String> colId;

    @FXML
    private TableColumn<CustomerTm,String> colName;

    @FXML
    private TableColumn<CustomerTm,String> colPhone;

    @FXML
    private TableColumn<CustomerTm,String> colAddress;

    private final CustomerBO customerBO =
            (CustomerBO) BOFactory.getBoFactory().getBO(BOFactory.BOTypes.CUSTOMER);

    public void initialize() {
        setCellValueFactory();
        loadNextId();
        loadAllCustomers();

//        tblCustomers.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
//            if(newVal != null){
//                setData(newVal);
//            }
//        });
        tblCustomers.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                loadCustomerToForm(newSelection);
            }
        });
    }

    private void setCellValueFactory(){
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
    }

//    private void loadNextId() {
//        try {
//            String currentId = customerBO.currentId();
//
//            if (currentId != null && !currentId.isEmpty()) {
//                // "C10" වැනි අගයකින් "C" අකුර ඉවත් කර "10" පමණක් ලබා ගනී
//                String numericPart = currentId.substring(1);
//
//                // ඉන්පසු එය අංකයක් (Integer) බවට හරවා 1ක් එකතු කරයි
//                int nextIdNumeric = Integer.parseInt(numericPart) + 1;
//
//                // නැවත "C" අකුර සමඟ නව අංකය එකතු කර TextField එකට දමයි
//                txtCustomerId.setText("C" + nextIdNumeric);
//            } else {
//                // Database එකේ කිසිම Customer කෙනෙක් නැති මුල්ම අවස්ථාව නම්
//                txtCustomerId.setText("C1");
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//            // Error එකක් වුවහොත් Default එකක් ලෙස C1 පෙන්වයි
//            txtCustomerId.setText("C1");
//        }
//    }
private void loadNextId() {
    try {
        String currentId = customerBO.currentId();
        System.out.println("Current ID from DB: " + currentId); // මෙතන වැටෙන්නේ මොකක්ද බලන්න

        if (currentId != null && !currentId.isEmpty()) {
            // "C" අකුර සම්පූර්ණයෙන්ම ඉවත් කර අංකය ලබා ගැනීම
            String numericPart = currentId.replace("C", "").trim();

            int nextNumericId = Integer.parseInt(numericPart) + 1;
            String nextId = "C" + nextNumericId;

            txtCustomerId.setText(nextId);
            System.out.println("Next ID generated: " + nextId);
        } else {
            txtCustomerId.setText("C1");
        }
    } catch (Exception e) {
        e.printStackTrace();
        txtCustomerId.setText("C1");
    }
}

    private void loadAllCustomers(){
        try{
            List<CustomerDTO> list = customerBO.loadAll();

            ObservableList<CustomerTm> obList = FXCollections.observableArrayList();

            for(CustomerDTO dto : list){
                obList.add(new CustomerTm(
                        dto.getId(),
                        dto.getName(),
                        dto.getPhone(),
                        dto.getAddress()
                ));
            }

            tblCustomers.setItems(obList);

        }catch (Exception e){
            e.printStackTrace();
        }
    }

    private void setData(CustomerTm tm){
        txtCustomerId.setText(tm.getId());
        txtCustomerName.setText(tm.getName());
        txtPhone.setText(tm.getPhone());
        txtAddress.setText(tm.getAddress());
    }

    @FXML
    public void btnAddCustomer(ActionEvent event) {

        if(txtCustomerName.getText().isBlank() || txtPhone.getText().isBlank()){
            new Alert(Alert.AlertType.WARNING,"Name and Phone required").show();
            return;
        }

        CustomerDTO dto = new CustomerDTO(
                txtCustomerId.getText(),
                txtCustomerName.getText(),
                txtPhone.getText(),
                txtAddress.getText()
        );

        try{
            boolean saved = customerBO.save(dto);

            if(saved){
                new Alert(Alert.AlertType.INFORMATION,"Customer Saved").show();
                loadAllCustomers();
                clearFields();
                loadNextId();
            }

        }catch (Exception e){
            new Alert(Alert.AlertType.ERROR,e.getMessage()).show();
        }
    }
    private void loadCustomerToForm(CustomerTm tm) {
        txtCustomerId.setText(tm.getId());
        txtCustomerName.setText(tm.getName());
        txtPhone.setText(tm.getPhone());
        txtAddress.setText(tm.getAddress());
    }

    @FXML
    public void btnUpdateCustomer(ActionEvent event) {

        CustomerDTO dto = new CustomerDTO(
                txtCustomerId.getText(),
                txtCustomerName.getText(),
                txtPhone.getText(),
                txtAddress.getText()
        );

        try{
            boolean updated = customerBO.update(dto);

            if(updated){
                new Alert(Alert.AlertType.INFORMATION,"Customer Updated").show();
                loadAllCustomers();
                clearFields();
                loadNextId();
            }

        }catch (Exception e){
            new Alert(Alert.AlertType.ERROR,e.getMessage()).show();
        }
    }

    @FXML
    public void btnDeleteCustomer(ActionEvent event) {

        String id = txtCustomerId.getText();

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete this customer?", ButtonType.OK, ButtonType.CANCEL);

        if(confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK){

            try{
                boolean deleted = customerBO.delete(id);

                if(deleted){
                    new Alert(Alert.AlertType.INFORMATION,"Customer Deleted").show();
                    loadAllCustomers();
                    clearFields();
                    loadNextId();
                }

            }catch (Exception e){
                new Alert(Alert.AlertType.ERROR,e.getMessage()).show();
            }
        }
    }

    @FXML
    public void btnClear() {
        clearFields();
    }

    private void clearFields(){
        txtCustomerName.clear();
        txtPhone.clear();
        txtAddress.clear();
        loadNextId();
        tblCustomers.getSelectionModel().clearSelection();
    }
}