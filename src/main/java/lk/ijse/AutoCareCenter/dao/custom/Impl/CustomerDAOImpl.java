package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.CustomerDAO;
import lk.ijse.AutoCareCenter.entity.Customer;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAOImpl implements CustomerDAO {

    @Override
    public ArrayList<Customer> loadAll() throws SQLException, ClassNotFoundException {

        ArrayList<Customer> allCustomers = new ArrayList<>();

        ResultSet rst = SqlUtil.execute("SELECT * FROM customer");

        while (rst.next()) {
            allCustomers.add(
                    new Customer(
                            rst.getString("id"),
                            rst.getString("name"),
                            rst.getString("phone"),
                            rst.getString("address")
                    )
            );
        }

        return allCustomers;
    }

    @Override
    public boolean save(Customer entity) throws SQLException, ClassNotFoundException {

        return SqlUtil.execute(
                "INSERT INTO customer (id, name, phone, address) VALUES (?, ?, ?, ?)",
                entity.getId(),
                entity.getName(),
                entity.getPhone(),
                entity.getAddress()
        );
    }

    @Override
    public boolean delete(String id) throws SQLException, ClassNotFoundException {

        return SqlUtil.execute(
                "DELETE FROM customer WHERE id = ?",
                id
        );
    }

    @Override
    public boolean update(Customer entity) throws SQLException, ClassNotFoundException {

        return SqlUtil.execute(
                "UPDATE customer SET name = ?, phone = ?, address = ? WHERE id = ?",
                entity.getName(),
                entity.getPhone(),
                entity.getAddress(),
                entity.getId()
        );
    }

    @Override
    public Customer searchById(String id) throws SQLException, ClassNotFoundException {

        ResultSet rst = SqlUtil.execute(
                "SELECT * FROM customer WHERE id = ?",
                id
        );

        if (rst.next()) {
            return new Customer(
                    rst.getString("id"),
                    rst.getString("name"),
                    rst.getString("phone"),
                    rst.getString("address")
            );
        }

        return null;
    }

    @Override
    public List<String> getIds() throws SQLException, ClassNotFoundException {

        List<String> ids = new ArrayList<>();

        ResultSet rst = SqlUtil.execute("SELECT id FROM customer");

        while (rst.next()) {
            ids.add(rst.getString(1));
        }

        return ids;
    }

    @Override
    public int getMaterialCount() throws SQLException, ClassNotFoundException {

        ResultSet rst = SqlUtil.execute("SELECT COUNT(*) AS count FROM customer");

        if (rst.next()) {
            return rst.getInt("count");
        }

        return 0;
    }

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {

        ResultSet rst = SqlUtil.execute(
                "SELECT id FROM Customer ORDER BY LENGTH(id) DESC, id DESC LIMIT 1;"
        );

        if (rst.next()) {
            return rst.getString("id");
        }

        return null;
    }
}