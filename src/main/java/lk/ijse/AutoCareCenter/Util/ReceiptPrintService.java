
package lk.ijse.AutoCareCenter.Util;

import javafx.application.Platform;
import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Paper;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Window;
import javafx.concurrent.Worker;
import javafx.beans.value.ChangeListener;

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

    // Existing Sales Receipt method - preserve its API.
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

    // Generic HTML printing method for Sales Receipt,
    // Loan Receipt and Customer Loan Summary.
    public void printHtml(
            String html,
            String jobName,
            Window owner,
            Runnable onPrinted,
            Runnable onFinished,
            Consumer<Throwable> onFailure
    ) {
        AtomicBoolean finished = new AtomicBoolean();

        Runnable finish = () -> {
            if (finished.compareAndSet(false, true)) {
                if (onFinished != null) {
                    onFinished.run();
                }
            }
        };

        Consumer<Throwable> fail = error -> {
            if (finished.get()) {
                return;
            }

            try {
                if (onFailure != null) {
                    onFailure.accept(error);
                }
            } finally {
                finish.run();
            }
        };

        try {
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

            new Scene(
                    new Group(webView),
                    contentWidthPx,
                    MINIMUM_VIEWPORT_HEIGHT_PX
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

                            if (newState == Worker.State.SUCCEEDED) {

                                engine.getLoadWorker()
                                        .stateProperty()
                                        .removeListener(this);

                                Platform.runLater(() ->
                                        preparePrint(
                                                engine,
                                                webView,
                                                owner,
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
                                        error == null
                                                ? new IllegalStateException(
                                                "Receipt HTML failed to render."
                                        )
                                                : error
                                );
                            }
                        }
                    };

            engine.getLoadWorker()
                    .stateProperty()
                    .addListener(stateListener);

            engine.loadContent(html);

        } catch (RuntimeException e) {
            fail.accept(e);
        }
    }

    private static void preparePrint(
            WebEngine engine,
            WebView webView,
            Window owner,
            double contentWidthPx,
            String jobName,
            Runnable onPrinted,
            Runnable finish,
            Consumer<Throwable> fail
    ) {

        try {

            Number measuredHeight = (Number) engine.executeScript(
                    "Math.max(document.body.scrollHeight, " +
                            "document.documentElement.scrollHeight)"
            );

            double contentHeightPx = Math.max(
                    MINIMUM_VIEWPORT_HEIGHT_PX,
                    measuredHeight.doubleValue()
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

            Platform.runLater(() ->
                    printPage(
                            engine,
                            owner,
                            contentHeightPx,
                            jobName,
                            onPrinted,
                            finish,
                            fail
                    )
            );

        } catch (RuntimeException e) {
            fail.accept(e);
        }
    }

    private static void printPage(
            WebEngine engine,
            Window owner,
            double contentHeightPx,
            String jobName,
            Runnable onPrinted,
            Runnable finish,
            Consumer<Throwable> fail
    ) {

        PrinterJob job = null;

        try {

            job = PrinterJob.createPrinterJob();

            if (job == null) {
                throw new IllegalStateException(
                        "No printer is available for receipt printing."
                );
            }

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

            if (!job.showPrintDialog(owner)) {
                job.cancelJob();
                finish.run();
                return;
            }

            engine.print(job);

            if (!job.endJob()) {
                throw new IllegalStateException(
                        "The receipt print job could not be completed."
                );
            }

            if (onPrinted != null) {
                onPrinted.run();
            }

            finish.run();

        } catch (RuntimeException e) {

            if (job != null) {
                job.cancelJob();
            }

            fail.accept(e);
        }
    }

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

        return selected;
    }

    private static double mmToPixels(double millimeters) {
        return millimeters * SCREEN_DPI / 25.4;
    }
}
