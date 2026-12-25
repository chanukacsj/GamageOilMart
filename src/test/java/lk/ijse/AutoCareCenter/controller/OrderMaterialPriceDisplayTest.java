package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import lk.ijse.AutoCareCenter.model.MaterialDetailsDTO;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;

public class OrderMaterialPriceDisplayTest {

    @BeforeClass
    public static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        if (!started.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX toolkit did not start");
        }
        Platform.setImplicitExit(false);
    }

    @Test
    public void displaysAndRefreshesStockAndWholesalePricesOnItemSelection() throws Exception {
        FutureTask<Void> task = new FutureTask<>(() -> {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/orders_form.fxml"));
            loader.setControllerFactory(type -> new TestOrdersFormController());
            loader.load();
            TestOrdersFormController controller = (TestOrdersFormController) loader.getController();

            @SuppressWarnings("unchecked")
            Map<String, MaterialDetailsDTO> materialMap =
                    (Map<String, MaterialDetailsDTO>) field(controller, "materialMap");
            materialMap.put("Item A", material("A", 80.25, 125.50, 100.75));
            materialMap.put("Item B", material("B", 41.75, 99.00, 72.40));

            @SuppressWarnings("unchecked")
            ComboBox<String> descriptions = (ComboBox<String>) field(controller, "cmbMaterialDesc");
            Label stockPrice = field(controller, "lblStockPrice", Label.class);
            Label wholesalePrice = field(controller, "lblWholesalePrice", Label.class);

            descriptions.setValue("Item A");
            controller.cmbMaterialDescOnAction(new ActionEvent());
            assertEquals("80.25", stockPrice.getText());
            assertEquals("100.75", wholesalePrice.getText());

            descriptions.setValue("Item B");
            controller.cmbMaterialDescOnAction(new ActionEvent());
            assertEquals("41.75", stockPrice.getText());
            assertEquals("72.4", wholesalePrice.getText());
            return null;
        });
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    private static MaterialDetailsDTO material(String code, double cost, double retail, double wholesale) {
        MaterialDetailsDTO dto = new MaterialDetailsDTO();
        dto.setCode(code);
        dto.setUnitCost(cost);
        dto.setUnitPrice(retail);
        dto.setCategory("Other");
        dto.setDescription(code);
        dto.setQtyOnHand(1);
        dto.setWholesalePrice(wholesale);
        return dto;
    }

    private static <T> T field(Object target, String name, Class<T> type) throws Exception {
        return type.cast(field(target, name));
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getSuperclass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static final class TestOrdersFormController extends OrdersFormController {
        @Override
        public void initialize() {
        }
    }
}
