package lk.ijse.AutoCareCenter.model.tm;

public class CashierTm {

    private String username;
    private String role;

    public CashierTm() {
    }

    public CashierTm(String username, String role) {
        this.username = username;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}