package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import lk.ijse.AutoCareCenter.model.tm.MaterialsTm;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ItemSaveFormSuggestionsFxmlTest {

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
    @SuppressWarnings("unchecked")
    public void everyItemSaveFormFiltersAndLoadsAnExistingTableSelection() throws Exception {
        List<FormCase> forms = List.of(
                new FormCase("/view/battery_form.fxml", BatteryFormController.class, new BatteryController(), controller -> ((BatteryFormController) controller).getMaterials(null)),
                new FormCase("/view/filter_form.fxml", FilterFormController.class, new FilterController(), controller -> ((FilterFormController) controller).getMaterials(null)),
                new FormCase("/view/nut_and_bolt.fxml", NutAndBoltFormController.class, new NutAndBoltController(), controller -> ((NutAndBoltFormController) controller).getMaterials(null)),
                new FormCase("/view/oil_form.fxml", OilFormController.class, new OilController(), controller -> ((OilFormController) controller).getMaterials(null)),
                new FormCase("/view/other.fxml", OtherFormController.class, new OtherController(), controller -> ((OtherFormController) controller).getMaterials(null)),
                new FormCase("/view/spare_form.fxml", SpareFormController.class, new SpareController(), controller -> ((SpareFormController) controller).getMaterials(null)),
                new FormCase("/view/tube_form.fxml", TubeFormController.class, new TubeController(), controller -> ((TubeFormController) controller).getMaterials(null)),
                new FormCase("/view/tyre_form.fxml", TyreFormController.class, new TyreController(), controller -> ((TyreFormController) controller).getMaterials(null))
        );

        for (FormCase form : forms) {
            runOnJavaFxThread(() -> {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(form.resource));
                loader.setControllerFactory(type -> {
                    if (type != form.controllerType) {
                        throw new IllegalArgumentException("Unexpected controller: " + type);
                    }
                    return form.controller;
                });
                loader.load();

                TextField description = field(form.controller, "txtDescription", TextField.class);
                TextField search = field(form.controller, "txtSearchDescription", TextField.class);
                TableView<MaterialsTm> table = field(form.controller, "tblMaterial", TableView.class);
                Label code = field(form.controller, "lblId", Label.class);
                TextField unitPrice = field(form.controller, "txtUnitPrice", TextField.class);

                MaterialsTm existing = new MaterialsTm(
                        "TEST-ITEM",
                        null,
                        "Brake Fluid",
                        125.50,
                        1500,
                        "Test",
                        "Test Brand",
                        "2026-01-01",
                        "Active",
                        "TEST-BARCODE",
                        90.00,
                        110.00
                );
                ObservableList<MaterialsTm> allItems = FXCollections.observableArrayList(existing);
                new MaterialDescriptionSuggestions(description, search, table, allItems);

                description.setText("brake");
                assertEquals(1, table.getItems().size());
                table.getSelectionModel().select(0);
                form.selectExisting.accept(form.controller);

                assertEquals("TEST-ITEM", code.getText());
                assertEquals("Brake Fluid", description.getText());
                assertEquals("125.5", unitPrice.getText());
                assertTrue(MaterialDescriptionSuggestions.hasExistingCode(allItems, code.getText()));
                assertFalse(MaterialDescriptionSuggestions.hasExistingCode(allItems, "NEW-ITEM"));
                if (form.controller instanceof OilFormController) {
                    assertEquals("TEST-ITEM", field(form.controller, "selectedMaterialCode", String.class));
                }
            });
        }
    }

    private static void runOnJavaFxThread(ThrowingRunnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(() -> {
            action.run();
            return null;
        });
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    private static <T> T field(Object target, String name, Class<T> type) throws Exception {
        Field field = target.getClass().getSuperclass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static final class FormCase {
        private final String resource;
        private final Class<?> controllerType;
        private final Object controller;
        private final Consumer<Object> selectExisting;

        private FormCase(String resource, Class<?> controllerType, Object controller, Consumer<Object> selectExisting) {
            this.resource = resource;
            this.controllerType = controllerType;
            this.controller = controller;
            this.selectExisting = selectExisting;
        }
    }

    private static final class BatteryController extends BatteryFormController {
        @Override public void initialize() {}
    }

    private static final class FilterController extends FilterFormController {
        @Override public void initialize() {}
    }

    private static final class NutAndBoltController extends NutAndBoltFormController {
        @Override public void initialize() {}
    }

    private static final class OilController extends OilFormController {
        @Override public void initialize() {}
    }

    private static final class OtherController extends OtherFormController {
        @Override public void initialize() {}
    }

    private static final class SpareController extends SpareFormController {
        @Override public void initialize() {}
    }

    private static final class TubeController extends TubeFormController {
        @Override public void initialize() {}
    }

    private static final class TyreController extends TyreFormController {
        @Override public void initialize() {}
    }
}
