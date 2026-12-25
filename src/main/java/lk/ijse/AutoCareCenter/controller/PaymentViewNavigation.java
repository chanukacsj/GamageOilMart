package lk.ijse.AutoCareCenter.controller;

import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.AnchorPane;

final class PaymentViewNavigation {
    private PaymentViewNavigation() {
    }

    static void showPage(AnchorPane currentPage, Parent nextPage) {
        Node ancestor = currentPage.getParent();
        while (ancestor != null) {
            if (ancestor instanceof ScrollPane scrollPane) {
                scrollPane.setContent(nextPage);
                return;
            }
            ancestor = ancestor.getParent();
        }
        if (currentPage.getScene() != null) {
            currentPage.getScene().setRoot(nextPage);
        } else {
            throw new IllegalStateException("Payment page is not attached to a scene");
        }
    }
}
