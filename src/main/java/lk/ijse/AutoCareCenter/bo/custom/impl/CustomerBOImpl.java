package lk.ijse.AutoCareCenter.bo.custom.impl;

import lk.ijse.AutoCareCenter.bo.custom.CustomerBO;
import lk.ijse.AutoCareCenter.dao.DAOFactory;
import lk.ijse.AutoCareCenter.dao.custom.CustomerDAO;
import lk.ijse.AutoCareCenter.entity.Customer;
import lk.ijse.AutoCareCenter.model.CustomerDTO;

import java.util.ArrayList;
import java.util.List;

public class CustomerBOImpl implements CustomerBO {

    private final CustomerDAO customerDAO =
            (CustomerDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.CUSTOMER);

    @Override
    public boolean save(CustomerDTO dto) throws Exception {

        Customer customer = new Customer(
                dto.getId(),
                dto.getName(),
                dto.getPhone(),
                dto.getAddress()

        );

        return customerDAO.save(customer);
    }

    @Override
    public boolean update(CustomerDTO dto) throws Exception {

        Customer customer = new Customer(
                dto.getId(),
                dto.getName(),
                dto.getPhone(),
                dto.getAddress()

        );

        return customerDAO.update(customer);
    }

    @Override
    public boolean delete(String id) throws Exception {
        return customerDAO.delete(id);
    }

    @Override
    public List<CustomerDTO> loadAll() throws Exception {

        List<Customer> all = customerDAO.loadAll();
        List<CustomerDTO> dtoList = new ArrayList<>();

        for(Customer c : all){
            dtoList.add(new CustomerDTO(
                    c.getId(),
                    c.getName(),
                    c.getPhone(),
                    c.getAddress()
            ));
        }

        return dtoList;
    }

    @Override
    public String currentId() throws Exception {
        return customerDAO.currentId();
    }
}