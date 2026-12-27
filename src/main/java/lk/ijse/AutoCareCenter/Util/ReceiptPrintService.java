
package lk.ijse.AutoCareCenter.Util;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.concurrent.Worker;
import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Paper;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ReceiptPrintService {

    private static final double PAPER_WIDTH_MM = 80.0;
    private static final double CONTENT_WIDTH_MM = 72.0;
    private static final double SCREEN_DPI = 96.0;
    private static final double PRINTER_DPI = 72.0;
    private static final double MINIMUM_VIEWPORT_HEIGHT_PX = 1.0;
    private static final double EXTRA_PAPER_HEIGHT_MM = 8.0;

    // Existing Sales Receipt API - preserved.
    public void print(
            ReceiptData receipt,
            Window owner,
            Runnable onPrinted,
            Runnable onFinished,
            Consumer<Throwable> onFailure
    ) {
        printHtml(
                ReceiptHtmlRenderer.render(receipt),
                "Gamage Oil Mart Sales Receipt",
                owner,
                onPrinted,
                onFinished,
                onFailure
        );
    }

    // Generic HTML printing method.
    // Used by Sales Receipt, Loan Receipt and Customer Loan Summary.
    public void printHtml(
            String html,
            String jobName,
            Window owner,
            Runnable onPrinted,
            Runnable onFinished,
            Consumer<Throwable> onFailure
    ) {

        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() ->
                    printHtml(
                            html,
                            jobName,
                            owner,
                            onPrinted,
                            onFinished,
                            onFailure
                    )
            );
            return;
        }

        AtomicBoolean finished = new AtomicBoolean(false);

        Stage webStage = new Stage();

        Runnable finish = () -> {
            if (finished.compareAndSet(false, true)) {
                try {
                    if (webStage.isShowing()) {
                        webStage.close();
                    }
                } finally {
                    if (onFinished != null) {
                        onFinished.run();
                    }
                }
            }
        };

        Consumer<Throwable> fail = error -> {

            if (finished.get()) {
                return;
            }

            try {
                System.err.println("DEBUG: Receipt printing failed.");

                if (error != null) {
                    error.printStackTrace();
                }

                if (onFailure != null) {
                    onFailure.accept(error);
                }

            } finally {
                finish.run();
            }
        };

        try {

            if (html == null || html.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Receipt HTML content is empty."
                );
            }

            double contentWidthPx = mmToPixels(CONTENT_WIDTH_MM);

            WebView webView = new WebView();

            webView.setPrefSize(
                    contentWidthPx,
                    MINIMUM_VIEWPORT_HEIGHT_PX
            );

            webView.resize(
                    contentWidthPx,
                    MINIMUM_VIEWPORT_HEIGHT_PX
            );

            Group root = new Group(webView);

            Scene scene = new Scene(
                    root,
                    contentWidthPx,
                    300
            );

            if (owner != null && owner.isShowing()) {
                webStage.initOwner(owner);
            }

            webStage.setTitle("Receipt Preview");
            webStage.setScene(scene);

            /*
             * Keep preview window invisible.
             * Stage must still be shown to create its native peer.
             */
            webStage.setOpacity(0.0);
            webStage.setX(-10000);
            webStage.setY(-10000);

            webStage.show();

            System.out.println(
                    "DEBUG: Hidden preview stage showing = "
                            + webStage.isShowing()
            );

            WebEngine engine = webView.getEngine();

            ChangeListener<Worker.State> stateListener =
                    new ChangeListener<>() {

                        @Override
                        public void changed(
                                javafx.beans.value.ObservableValue<? extends Worker.State> observable,
                                Worker.State oldState,
                                Worker.State newState
                        ) {

                            System.out.println(
                                    "DEBUG: WebEngine state changed: "
                                            + oldState + " -> " + newState
                            );

                            if (newState == Worker.State.SUCCEEDED) {

                                engine.getLoadWorker()
                                        .stateProperty()
                                        .removeListener(this);

                                System.out.println(
                                        "DEBUG: Receipt HTML loaded successfully."
                                );

                                Platform.runLater(() ->
                                        preparePrint(
                                                engine,
                                                webView,
                                                webStage,
                                                contentWidthPx,
                                                jobName,
                                                onPrinted,
                                                finish,
                                                fail
                                        )
                                );

                            } else if (newState == Worker.State.FAILED) {

                                engine.getLoadWorker()
                                        .stateProperty()
                                        .removeListener(this);

                                Throwable error =
                                        engine.getLoadWorker().getException();

                                fail.accept(
                                        error != null
                                                ? error
                                                : new IllegalStateException(
                                                "Receipt HTML failed to render."
                                        )
                                );

                            } else if (newState == Worker.State.CANCELLED) {

                                engine.getLoadWorker()
                                        .stateProperty()
                                        .removeListener(this);

                                fail.accept(
                                        new IllegalStateException(
                                                "Receipt HTML loading was cancelled."
                                        )
                                );
                            }
                        }
                    };

            engine.getLoadWorker()
                    .stateProperty()
                    .addListener(stateListener);

            System.out.println("DEBUG: HTML loading started");
            System.out.println("DEBUG: Loading receipt HTML...");

            engine.loadContent(html);

        } catch (Exception e) {

            e.printStackTrace();
            fail.accept(e);
        }
    }

    // Measure HTML and prepare WebView before printing.
    private static void preparePrint(
            WebEngine engine,
            WebView webView,
            Stage webStage,
            double contentWidthPx,
            String jobName,
            Runnable onPrinted,
            Runnable finish,
            Consumer<Throwable> fail
    ) {

        try {

            System.out.println("DEBUG: Preparing receipt...");

            Number measuredHeight = (Number) engine.executeScript(
                    "Math.max(" +
                            "document.body.scrollHeight," +
                            "document.documentElement.scrollHeight" +
                            ")"
            );

            double contentHeightPx = Math.max(
                    MINIMUM_VIEWPORT_HEIGHT_PX,
                    measuredHeight.doubleValue()
            );

            System.out.println(
                    "DEBUG: Receipt content height = "
                            + contentHeightPx
            );

            webView.setPrefSize(
                    contentWidthPx,
                    contentHeightPx
            );

            webView.resize(
                    contentWidthPx,
                    contentHeightPx
            );

            webView.applyCss();
            webView.layout();

            // Keep the hidden window sized to the receipt.
            webStage.setWidth(contentWidthPx + 30);

            webStage.setHeight(
                    Math.min(contentHeightPx + 80, 600)
            );

            // Ensure the preview stays invisible and off-screen.
            webStage.setOpacity(0.0);
            webStage.setX(-10000);
            webStage.setY(-10000);

            Platform.runLater(() ->
                    printPage(
                            engine,
                            webStage,
                            contentHeightPx,
                            jobName,
                            onPrinted,
                            finish,
                            fail
                    )
            );

        } catch (Exception e) {

            e.printStackTrace();
            fail.accept(e);
        }
    }

    // Create and execute the actual printer job.
    private static void printPage(
            WebEngine engine,
            Stage webStage,
            double contentHeightPx,
            String jobName,
            Runnable onPrinted,
            Runnable finish,
            Consumer<Throwable> fail
    ) {

        PrinterJob job = null;

        try {

            System.out.println("DEBUG: Creating PrinterJob...");

            job = PrinterJob.createPrinterJob();

            if (job == null) {
                throw new IllegalStateException(
                        "No printer is available for receipt printing."
                );
            }

            System.out.println(
                    "DEBUG: Selected printer = "
                            + job.getPrinter().getName()
            );

            double contentHeightMm =
                    contentHeightPx * 25.4 / SCREEN_DPI;

            Paper receiptPaper = findReceiptPaper(
                    job,
                    contentHeightMm + EXTRA_PAPER_HEIGHT_MM
            );

            PageLayout pageLayout =
                    job.getPrinter().createPageLayout(
                            receiptPaper,
                            PageOrientation.PORTRAIT,
                            Printer.MarginType.HARDWARE_MINIMUM
                    );

            job.getJobSettings().setJobName(jobName);
            job.getJobSettings().setPageLayout(pageLayout);

            System.out.println(
                    "DEBUG: Opening print dialog..."
            );

            /*
             * The invisible Stage must remain showing.
             * It provides the native peer required by JavaFX.
             */
            if (!webStage.isShowing()) {

                webStage.setOpacity(0.0);
                webStage.setX(-10000);
                webStage.setY(-10000);

                webStage.show();
            }

            if (!webStage.isShowing()) {
                throw new IllegalStateException(
                        "Unable to initialize receipt preview window."
                );
            }

            boolean accepted = job.showPrintDialog(webStage);

            if (!accepted) {

                System.out.println(
                        "DEBUG: Printing cancelled by user."
                );

                job.cancelJob();
                finish.run();
                return;
            }

            System.out.println(
                    "DEBUG: Print dialog accepted."
            );

            System.out.println(
                    "DEBUG: Sending receipt to printer..."
            );

            // JavaFX WebEngine.print() returns void.
            engine.print(job);

            System.out.println(
                    "DEBUG: WebView print submitted."
            );

            if (!job.endJob()) {
                throw new IllegalStateException(
                        "The receipt print job could not be completed."
                );
            }

            System.out.println(
                    "DEBUG: Receipt print job completed."
            );

            if (onPrinted != null) {
                onPrinted.run();
            }

            finish.run();

        } catch (Exception e) {

            if (job != null) {
                job.cancelJob();
            }

            e.printStackTrace();
            fail.accept(e);
        }
    }

    // Find a supported 80mm receipt paper size.
    private static Paper findReceiptPaper(
            PrinterJob job,
            double requiredHeightMm
    ) {

        Set<Paper> supportedPapers = job.getPrinter()
                .getPrinterAttributes()
                .getSupportedPapers();

        Paper smallestAdequate = null;
        Paper largestReceiptPaper = null;

        for (Paper paper : supportedPapers) {

            double widthMm =
                    paper.getWidth() * 25.4 / PRINTER_DPI;

            if (Math.abs(widthMm - PAPER_WIDTH_MM) > 3.0) {
                continue;
            }

            if (largestReceiptPaper == null
                    || paper.getHeight() > largestReceiptPaper.getHeight()) {

                largestReceiptPaper = paper;
            }

            double heightMm =
                    paper.getHeight() * 25.4 / PRINTER_DPI;

            if (heightMm >= requiredHeightMm
                    && (smallestAdequate == null
                    || paper.getHeight() < smallestAdequate.getHeight())) {

                smallestAdequate = paper;
            }
        }

        Paper selected = smallestAdequate == null
                ? largestReceiptPaper
                : smallestAdequate;

        if (selected == null) {

            throw new IllegalStateException(
                    "The selected printer has no configured 80mm paper size. "
                            + "Configure an 80mm receipt paper size in the printer driver."
            );
        }

        System.out.println(
                "DEBUG: Receipt paper selected = "
                        + selected.getName()
        );

        return selected;
    }

    private static double mmToPixels(double millimeters) {
        return millimeters * SCREEN_DPI / 25.4;
    }
}
