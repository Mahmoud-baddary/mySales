package com.baddary.mysales.controller;

import com.baddary.mysales.MainApplication;
import com.baddary.mysales.dto.CustomerDTO;
import com.baddary.mysales.dto.PageResponse;
import com.baddary.mysales.enums.CustomerStatus;

import java.io.IOException;
import java.util.List;

import com.baddary.mysales.helper.Helper;
import com.baddary.mysales.mapper.CustomerMapper;
import com.baddary.mysales.row.CustomerBalanceRow;
import com.baddary.mysales.service.CustomerApiService;

import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.ComboBox;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.Label;

public class CustomerBalanceController {
    @FXML
    private TextField tfSearch;
    @FXML
    private Label lblPageInfo;
    @FXML
    private Button btnPrev;
    @FXML
    private Button btnNext;
    @FXML
    private ComboBox<String> cbFilter;
    @FXML
    private Button btnSearch;
    @FXML
    private Button btnReset;
    @FXML
    private TableView<CustomerBalanceRow> tblCustomers;
    @FXML
    private TableColumn<CustomerBalanceRow, Number> colId;
    @FXML
    private TableColumn<CustomerBalanceRow, String> colName;
    @FXML
    private TableColumn<CustomerBalanceRow, Number> colBalance;
    @FXML
    private TableColumn<CustomerBalanceRow, String> colStatus;
    @FXML
    private Button btnSettle;
    @FXML
    private Button btnRefresh;
    @FXML
    private Label lblStatus;

    private final CustomerApiService customerApiService = new CustomerApiService();
    private final ObservableList<CustomerBalanceRow> customerRows = FXCollections.observableArrayList();
    private Stage stage;
    private IntegerProperty currentPage = new SimpleIntegerProperty(0);
    private IntegerProperty totalPages = new SimpleIntegerProperty(0);
    private static final int PAGE_SIZE = 10;

    public void initialize(Stage stage) {
        this.stage = stage;
        setUpColumns();
        // Disable settle button if no selection
        btnSettle.disableProperty().bind(tblCustomers.getSelectionModel().selectedItemProperty().isNull());
        cbFilter.getItems().addAll("ALL", CustomerStatus.OWES.name(),
                CustomerStatus.DESERVES.name(), CustomerStatus.SETTLED.name());
        cbFilter.getSelectionModel().select("ALL");
        btnPrev.disableProperty().bind(currentPage.lessThanOrEqualTo(0));
        btnNext.disableProperty().bind(currentPage.greaterThanOrEqualTo(totalPages.subtract(1)));
        lblPageInfo.textProperty().bind(
                Bindings.concat("Page ", currentPage.add(1), " of ", Bindings.max(totalPages, 1)));
    }

    private void setUpColumns() {
        colId.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        colName.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        colBalance.setCellValueFactory(cellData -> cellData.getValue().balanceProperty());
        colStatus.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        tblCustomers.setItems(customerRows);
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        String name = tfSearch.getText().trim();
        String status = cbFilter.getValue();
        Task<PageResponse<CustomerDTO>> searchAsync = customerApiService.searchByNameAndBalanceStatusAsync(name, status,
                currentPage.get(), PAGE_SIZE);
        Helper.startTask(searchAsync, e -> {
            PageResponse<CustomerDTO> pageData = searchAsync.getValue();
            List<CustomerDTO> customers = pageData.getContent();
            customerRows.clear();
            customerRows.addAll(customers.stream().map(CustomerMapper::toBalanceRow).toList());
            totalPages.set(pageData.getTotalPages());
            currentPage.set(pageData.getNumber());
        }, null, this.stage);
    }

    @FXML
    private void handleReset(ActionEvent event) {
        tfSearch.clear();
        cbFilter.getSelectionModel().select("ALL");
        currentPage.set(0);
        totalPages.set(0);
    }

    @FXML
    private void handleSettle(ActionEvent event) throws IOException {
        CustomerBalanceRow selected = tblCustomers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            lblStatus.setText("No customer selected.");
            return;
        }
        // showSettleDialog(selected);
        if (selected.getStatus().equals(CustomerStatus.SETTLED.name())) {
            Helper.createAlertInfo("No Action needed", "The balance of this customer is SELTTLED");
            return;
        }
        showBalanceDetails(selected);
    }

    private void showBalanceDetails(CustomerBalanceRow selected) throws IOException {
        FXMLLoader loader = new FXMLLoader(MainApplication.class.getResource("settle_customer_balance.fxml"));
        Parent root = loader.load();
        Stage stage1 = new Stage();
        stage1.setTitle("Settle Customer Balance");
        stage1.initOwner(this.stage);
        stage1.initModality(Modality.APPLICATION_MODAL);
        Scene scene = new Scene(root);
        Helper.loadStyle(scene);
        SettleCustomerBalanceController controller = loader.getController();
        controller.initialize(stage1, selected);
        stage1.setScene(scene);
        stage1.setMinHeight(500);
        stage1.setMinWidth(700);
        // stage1.sizeToScene();
        stage1.show();
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
    }

    @FXML
    private void handlePrev(ActionEvent event) {
        if (currentPage.get() > 0) {
            currentPage.set(currentPage.get() - 1);
            handleSearch(event);
        }
    }

    @FXML
    private void handleNext(ActionEvent event) {
        if (currentPage.get() + 1 < totalPages.get()) {
            currentPage.set(currentPage.get() + 1);
            handleSearch(event);
        }
    }
}
