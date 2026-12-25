package lk.ijse.AutoCareCenter.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.AnchorPane;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

public class PaymentNavigationFxmlTest {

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
    public void paymentAndFinancialSummaryViewsLoadWithTheirActionBindings() throws Exception {
        Parent payments = load("/view/AllPay.fxml");
        Parent summary = load("/view/FinancialSummary.fxml");

        assertNotNull(payments);
        assertNotNull(summary);

        FutureTask<Void> navigationTask = new FutureTask<>(() -> {
            ScrollPane host = new ScrollPane();
            host.setContent(payments);
            Scene scene = new Scene(host, 1280, 900);
            host.applyCss();
            host.layout();
            assertSame(host, scene.getRoot());
            PaymentViewNavigation.showPage((AnchorPane) payments, summary);
            assertSame(summary, host.getContent());
            PaymentViewNavigation.showPage((AnchorPane) summary, payments);
            assertSame(payments, host.getContent());
            return null;
        });
        Platform.runLater(navigationTask);
        navigationTask.get(15, TimeUnit.SECONDS);
    }

    private static Parent load(String resource) throws Exception {
        FutureTask<Parent> loadTask = new FutureTask<>(() -> {
            FXMLLoader loader = new FXMLLoader(
                    PaymentNavigationFxmlTest.class.getResource(resource)
            );
            loader.setControllerFactory(type -> {
                if (type == PaymentViewController.class) {
                    return new TestPaymentViewController();
                }
                if (type == FinancialSummaryController.class) {
                    return new TestFinancialSummaryController();
                }
                throw new IllegalArgumentException("Unexpected controller: " + type);
            });
            return loader.load();
        });
        Platform.runLater(loadTask);
        return loadTask.get(15, TimeUnit.SECONDS);
    }

    private static final class TestPaymentViewController extends PaymentViewController {
        @Override
        public void initialize() {
        }
    }

    private static final class TestFinancialSummaryController extends FinancialSummaryController {
        @Override
        public void initialize() {
        }
    }
}
