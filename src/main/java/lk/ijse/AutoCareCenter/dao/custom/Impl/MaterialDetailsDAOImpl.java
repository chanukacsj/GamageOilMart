package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.controller.BarcodeGenerator;
import lk.ijse.AutoCareCenter.controller.BarcodeUtil;
import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.MaterialDetailDAO;
import lk.ijse.AutoCareCenter.entity.MaterialDetails;
import lk.ijse.AutoCareCenter.model.MaterialDetailsDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MaterialDetailsDAOImpl implements MaterialDetailDAO {

    @Override
    public ArrayList<MaterialDetails> loadAll() throws SQLException, ClassNotFoundException {
        ArrayList<MaterialDetails> allMaterialDetails = new ArrayList<>();
        ResultSet rst = SqlUtil.execute("SELECT * FROM material_details");
        while (rst.next()) {
            allMaterialDetails.add(new MaterialDetails(
                    rst.getString("code"),
                    rst.getString("supId"),
                    rst.getString("description"),
                    rst.getDouble("unitPrice"),
                    rst.getInt("qtyOnHand"),
                    rst.getString("category"),
                    rst.getString("brand"),
                    rst.getString("addedDate"),
                    rst.getString("status"),
                    rst.getString("barcode"),
                    rst.getDouble("unitCost"),
                    rst.getDouble("wholesalePrice")
            ));

        }
        return allMaterialDetails;
    }

    @Override
    public boolean save(MaterialDetails entity) throws Exception {

        if (entity.getBarcode() == null || entity.getBarcode().isBlank()) {

            String barcode = BarcodeGenerator.generateBarcode();
            entity.setBarcode(barcode);
            BarcodeUtil.generateBarcodeImage(barcode);
            System.out.println("barcode gen");
        }
        System.out.println(entity.getBarcode() + "barcode");
        System.out.println(entity.getCategory());
        return SqlUtil.execute(
                "INSERT INTO material_details " +
                        "(code,supId,description,unitPrice,qtyOnHand,category,brand,addedDate,status,barcode,unitCost,wholesalePrice) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",

                entity.getCode(),
                entity.getSupId(),
                entity.getDescription(),
                entity.getUnitPrice(),
                entity.getQtyOnHand(),
                entity.getCategory(),
                entity.getBrand(),
                entity.getAddedDate(),
                entity.getStatus(),
                entity.getBarcode(),
                entity.getUnitCost(),
                entity.getWholesalePrice()
        );
    }

    @Override
    public boolean update(MaterialDetails entity) throws SQLException, ClassNotFoundException {
        System.out.println("entity = ");
        System.out.println(entity.getUnitCost());
        System.out.println(entity.getWholesalePrice());
        return SqlUtil.execute(
                "UPDATE material_details\n" +
                        "SET supId = ?, description = ?, unitPrice = ?, qtyOnHand = ?, category = ?, brand = ?, addedDate = ?, status = ?, unitCost = ?, wholesalePrice = ?\n" +
                        "WHERE code = ?\n",

                entity.getSupId(),          // 1
                entity.getDescription(),    // 2
                entity.getUnitPrice(),      // 3
                entity.getQtyOnHand(),      // 4
                entity.getCategory(),       // 5
                entity.getBrand(),          // 6
                entity.getAddedDate(),      // 7
                entity.getStatus(),         // 8
                entity.getUnitCost(),       // 9
                entity.getWholesalePrice(), // 10
                entity.getCode()            // 11

        );
    }


    @Override
    public MaterialDetails searchById(String code) throws SQLException, ClassNotFoundException {
        ResultSet rst = SqlUtil.execute(
                "SELECT * FROM material_details WHERE code = ?", code
        );

        if (rst.next()) {
            return new MaterialDetails(
                    rst.getString("code"),
                    rst.getString("supId"),
                    rst.getString("description"),
                    rst.getDouble("unitPrice"),
                    rst.getInt("qtyOnHand"),
                    rst.getString("category"),
                    rst.getString("brand"),
                    rst.getString("addedDate"),
                    rst.getString("status"),
                    rst.getDouble("unitCost"),
                    rst.getDouble("wholesalePrice")
            );
        }
        return null;
    }


    @Override
    public boolean delete(String code) throws SQLException, ClassNotFoundException {
        return SqlUtil.execute("DELETE FROM material_details WHERE code = ?", code);
    }

    @Override
    public List<String> getIds() throws SQLException, ClassNotFoundException {
        List<String> ids = new ArrayList<>();
        ResultSet rst = SqlUtil.execute("SELECT code FROM material_details");
        while (rst.next()) {
            ids.add(rst.getString("code"));
        }
        return ids;
    }

    @Override
    public int getMaterialCount() throws SQLException, ClassNotFoundException {
        ResultSet rst = SqlUtil.execute("SELECT COUNT(*) AS material_count FROM material_details");
        if (rst.next()) {
            return rst.getInt("material_count");
        }
        return 0;
    }

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {
        System.out.println("in currentId method");
        ResultSet rst = SqlUtil.execute(
                "SELECT code FROM material_details ORDER BY CAST(SUBSTR(code, 2) AS SIGNED) DESC LIMIT 1"
        );


        if (rst.next()) {
            String code = rst.getString("code");
            return code;
        } else {
            System.out.println("No code found in material_details table!");
        }

        return null;
    }


    @Override
    public ArrayList<MaterialDetailsDTO> loadAllByCategory(String category) {
        ArrayList<MaterialDetailsDTO> list = new ArrayList<>();
        try {
            int codeNumberStart = getPrefix(category).length() + 1;
            ResultSet rs = SqlUtil.execute(
                    "SELECT * FROM material_details WHERE category = ? " +
                            "ORDER BY CAST(SUBSTRING(code, ?) AS UNSIGNED), code",
                    category,
                    codeNumberStart
            );
            while (rs.next()) {
                list.add(new MaterialDetailsDTO(
                        rs.getString("code"),
                        rs.getString("supId"),
                        rs.getString("description"),
                        rs.getDouble("unitPrice"),
                        rs.getInt("qtyOnHand"),
                        rs.getString("category"),
                        rs.getString("brand"),
                        rs.getString("addedDate"),
                        rs.getString("status"),
                        rs.getString("barcode"),
                        rs.getDouble("unitCost"),
                        rs.getDouble("wholesalePrice")
                ));
            }
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }
        return list;
    }


    @Override
    public List<String> getCodes() throws SQLException, ClassNotFoundException {
        List<String> codes = new ArrayList<>();
        ResultSet rst = SqlUtil.execute("SELECT code FROM material_details");
        while (rst.next()) {
            codes.add(rst.getString("code"));
        }
        return codes;
    }

    @Override
    public String getDescriptionByCode(String code) throws Exception {
        ResultSet rst = SqlUtil.execute("SELECT description FROM material_details WHERE code=?", code);
        return rst.next() ? rst.getString("description") : null;
    }

    @Override
    public MaterialDetailsDTO findByBarcode(String barcode) {

        try {
            ResultSet rst = SqlUtil.execute(
                    "SELECT * FROM material_details WHERE barcode = ?",
                    barcode
            );

            if (rst.next()) {
                return new MaterialDetailsDTO(
                        rst.getString("code"),
                        rst.getString("supId"),
                        rst.getString("description"),
                        rst.getDouble("unitPrice"),
                        rst.getInt("qtyOnHand"),
                        rst.getString("category"),
                        rst.getString("brand"),
                        rst.getString("addedDate"),
                        rst.getString("status"),
                        rst.getString("barcode"),
                        rst.getDouble("unitCost"),
                        rst.getDouble("wholesalePrice")
                );
            }

        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public double getUnitCostByCode(String code) {
        try {
            ResultSet rs = SqlUtil.execute(
                    "SELECT unitCost FROM material_details WHERE code = ?", code
            );
            if (rs.next()) {
                return rs.getDouble("unitCost");
            }
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }
        return 0.0; // default value if not found
    }
    @Override
    public String getNextCodeByCategory(String category)
            throws SQLException, ClassNotFoundException {

        String prefix = getPrefix(category);

        String sql =
                "SELECT MAX(CAST(SUBSTRING(code, ?) AS UNSIGNED)) AS maxNo " +
                        "FROM material_details " +
                        "WHERE category = ? AND code LIKE ?";

        ResultSet rst = SqlUtil.execute(
                sql,
                prefix.length() + 1,
                category,
                prefix + "%"
        );

        int nextNumber = 1;

        if (rst.next()) {
            int maxNo = rst.getInt("maxNo");

            if (!rst.wasNull()) {
                nextNumber = maxNo + 1;
            }
        }

        return prefix + String.format("%03d", nextNumber);
    }

    private String getPrefix(String category) {

        return switch (category) {
            case "Oil" -> "OIL";
            case "Filter" -> "FIL";
            case "Tyres" -> "TYR";
            case "Battery" -> "BAT";
            case "Nut & Bolt" -> "NBT";
            case "Spare Parts" -> "SPR";
            case "Tube" -> "TUB";
            case "Other" -> "OTH";

            default -> throw new IllegalArgumentException(
                    "Unknown material category: " + category
            );
        };
    }
}
