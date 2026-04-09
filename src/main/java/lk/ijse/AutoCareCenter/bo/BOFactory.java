package lk.ijse.AutoCareCenter.bo;

import lk.ijse.AutoCareCenter.bo.custom.impl.*;

public class BOFactory {
    private static BOFactory boFactory;

    private BOFactory() {

    }

    public static BOFactory getBoFactory() {
        return (boFactory == null) ? boFactory = new BOFactory() : boFactory;
    }

    public enum BOTypes {
        SUPPLIER, MATERIAL, MATERIALDETAILS, PO, PAYMENT, LOAN, CHEQUE, LOANITEM, AGENTCOMMISSION, CUSTOMER
    }

    public SuperBO getBO(BOTypes types) {
        switch (types) {
            case SUPPLIER:
                return new SupplierBOImpl();
            case MATERIAL:
                return new MaterialBOImpl();
            case PO:
                return new PurchaseOrderBOImpl();
            case MATERIALDETAILS:
                return new MaterialDetailBOImpl();
            case PAYMENT:
                return new PaymentBOImpl();
            case LOAN:
                return new LoanBOImpl();
            case CHEQUE:
                return new ChequeBOImpl();
            case LOANITEM:
                return new LoanItemBOImpl();
            case AGENTCOMMISSION:
                return new AgentCommissionBOImpl();
            case CUSTOMER:
                return new CustomerBOImpl();
            default:
                return null;
        }
    }

}
