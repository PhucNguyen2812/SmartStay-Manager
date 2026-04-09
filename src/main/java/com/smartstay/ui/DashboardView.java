package com.smartstay.ui;

import com.smartstay.db.DatabaseConfig;
import com.smartstay.db.PhongRepository;
import com.smartstay.jni.NativeBillingConnector;
import com.smartstay.model.Phong;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * DashboardView - Màn hình Dashboard hiển thị Grid các phòng.
 *
 * Layout: Pure Java code (không dùng FXML).
 * Card size: 150x150 px
 * Màu sắc: Xanh=Trống, Đỏ=DaDat, Vàng=DangDon
 * Data loading: JavaFX Background Thread (Task) để tránh lag UI.
 */
public class DashboardView {

    private static final Logger logger = LoggerFactory.getLogger(DashboardView.class);

    // --- Grid config ---
    private static final int CARD_WIDTH  = 150;
    private static final int CARD_HEIGHT = 150;
    private static final int COLS        = 5;
    private static final int GAP         = 12;

    // --- Màu trạng thái (theo RESEARCH.md) ---
    private static final String COLOR_TRONG    = "#27ae60";  // Xanh lá
    private static final String COLOR_DADAT    = "#e74c3c";  // Đỏ
    private static final String COLOR_DANGDON  = "#f39c12";  // Vàng cam
    private static final String COLOR_UNKNOWN  = "#95a5a6";  // Xám

    private final ViewManager viewManager;
    private final PhongRepository phongRepository;

    // UI components
    private FlowPane gridPane;
    private Label statusLabel;
    private Label nativeBadge;

    public DashboardView(ViewManager viewManager, PhongRepository phongRepository) {
        this.viewManager = viewManager;
        this.phongRepository = phongRepository;
    }

    // ==========================================================================
    // Build Scene
    // ==========================================================================

    public Scene buildScene() {
        // --- Header ---
        Label titleLabel = new Label("🏨 SmartStay Manager - Dashboard");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.WHITE);

        nativeBadge = buildNativeBadge();

        HBox header = new HBox(16, titleLabel, nativeBadge);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 16, 24));
        header.setStyle("-fx-background-color: #1a252f;");

        // --- Status bar ---
        statusLabel = new Label("Đang tải danh sách phòng...");
        statusLabel.setFont(Font.font("Segoe UI", 12));
        statusLabel.setTextFill(Color.web("#bdc3c7"));
        statusLabel.setPadding(new Insets(8, 24, 8, 24));

        // --- Legend ---
        HBox legend = buildLegend();

        // --- Grid (FlowPane tự xuống dòng) ---
        gridPane = new FlowPane();
        gridPane.setHgap(GAP);
        gridPane.setVgap(GAP);
        gridPane.setPadding(new Insets(20));
        gridPane.setPrefWrapLength((CARD_WIDTH + GAP) * COLS);

        // Loading indicator trong grid
        ProgressIndicator spinner = new ProgressIndicator(-1);
        spinner.setPrefSize(48, 48);
        gridPane.getChildren().add(spinner);

        ScrollPane scrollPane = new ScrollPane(gridPane);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #2c3e50; -fx-background-color: #2c3e50;");

        // --- Root layout ---
        VBox root = new VBox();
        root.setStyle("-fx-background-color: #2c3e50;");
        root.getChildren().addAll(header, legend, statusLabel, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Scene scene = new Scene(root, (CARD_WIDTH + GAP) * COLS + 48, 700);
        scene.setFill(Color.web("#2c3e50"));

        // Tải dữ liệu background
        loadPhongDataAsync();

        return scene;
    }

    // ==========================================================================
    // Background Data Loading
    // ==========================================================================

    private void loadPhongDataAsync() {
        Task<List<Phong>> loadTask = new Task<>() {
            @Override
            protected List<Phong> call() {
                logger.info("📡 Đang truy vấn danh sách phòng từ PostgreSQL...");
                return phongRepository.findAll();
            }
        };

        loadTask.setOnSucceeded(event -> {
            List<Phong> danhSachPhong = loadTask.getValue();
            logger.info("✅ Tải xong {} phòng.", danhSachPhong.size());
            renderGrid(danhSachPhong);
            updateStatusBar(danhSachPhong);
        });

        loadTask.setOnFailed(event -> {
            Throwable ex = loadTask.getException();
            logger.error("❌ Lỗi tải dữ liệu phòng: {}", ex.getMessage(), ex);
            Platform.runLater(() -> {
                statusLabel.setText("❌ Lỗi kết nối Database. Kiểm tra PostgreSQL tại localhost:5432.");
                statusLabel.setTextFill(Color.web("#e74c3c"));
                gridPane.getChildren().clear();
                Label errLabel = new Label("Không thể kết nối CSDL.\n" + ex.getMessage());
                errLabel.setTextFill(Color.web("#e74c3c"));
                gridPane.getChildren().add(errLabel);
            });
        });

        Thread thread = new Thread(loadTask);
        thread.setDaemon(true);
        thread.start();
    }

    // ==========================================================================
    // Render Grid
    // ==========================================================================

    private void renderGrid(List<Phong> danhSachPhong) {
        Platform.runLater(() -> {
            gridPane.getChildren().clear();
            for (Phong phong : danhSachPhong) {
                VBox card = buildRoomCard(phong);
                gridPane.getChildren().add(card);
            }
        });
    }

    private VBox buildRoomCard(Phong phong) {
        // Xác định màu theo trạng thái
        String bgColor = switch (phong.getTrangthai()) {
            case "Trong"    -> COLOR_TRONG;
            case "DaDat"    -> COLOR_DADAT;
            case "DangDon"  -> COLOR_DANGDON;
            default         -> COLOR_UNKNOWN;
        };

        // Icon trạng thái
        String icon = switch (phong.getTrangthai()) {
            case "Trong"    -> "✅";
            case "DaDat"    -> "🔴";
            case "DangDon"  -> "🧹";
            default         -> "❓";
        };

        // Tên phòng
        Label nameLabel = new Label(phong.getTenphong());
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        nameLabel.setTextFill(Color.WHITE);

        // Loại phòng
        Label typeLabel = new Label(phong.getLoaiphong());
        typeLabel.setFont(Font.font("Segoe UI", 11));
        typeLabel.setTextFill(Color.web("#ecf0f1"));

        // Giá
        Label priceLabel = new Label(formatGia(phong.getGia()) + " ₫");
        priceLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        priceLabel.setTextFill(Color.WHITE);

        // Trạng thái với icon
        Label statusIconLabel = new Label(icon + " " + phong.getTrangthai());
        statusIconLabel.setFont(Font.font("Segoe UI", 11));
        statusIconLabel.setTextFill(Color.web("#ecf0f1"));

        // Card layout
        VBox card = new VBox(6, nameLabel, typeLabel, priceLabel, statusIconLabel);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.setMaxSize(CARD_WIDTH, CARD_HEIGHT);
        card.setPadding(new Insets(12));
        card.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-background-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 6, 0, 0, 3);" +
            "-fx-cursor: hand;"
        );

        // --- Hover effect ---
        card.setOnMouseEntered(e -> card.setStyle(
            "-fx-background-color: derive(" + bgColor + ", 20%);" +
            "-fx-background-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 12, 0, 0, 5);" +
            "-fx-cursor: hand;" +
            "-fx-scale-x: 1.05;" +
            "-fx-scale-y: 1.05;"
        ));
        card.setOnMouseExited(e -> card.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-background-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 6, 0, 0, 3);" +
            "-fx-cursor: hand;" +
            "-fx-scale-x: 1.0;" +
            "-fx-scale-y: 1.0;"
        ));

        // --- Click: Mở màn hình Billing với roomId ---
        card.setOnMouseClicked(e -> onRoomCardClicked(phong));

        return card;
    }

    // ==========================================================================
    // Event Handlers
    // ==========================================================================

    private void onRoomCardClicked(Phong phong) {
        logger.info("🖱️ Người dùng click vào: {} (ID={})", phong.getTenphong(), phong.getMaphong());

        // Kiểm tra DLL trước khi mở Billing (Fail-Safe)
        if (!NativeBillingConnector.isLibraryLoaded()) {
            showNativeLibraryWarning();
        }

        // Chuyển scene bằng ViewManager
        viewManager.showBilling(phong);
    }

    private void showNativeLibraryWarning() {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cảnh báo Native Library");
            alert.setHeaderText("Thư viện tính toán native chưa được nạp!");
            alert.setContentText(
                NativeBillingConnector.getLoadErrorMessage() + "\n\n" +
                "Màn hình Billing sẽ mở nhưng tính năng tính toán sẽ bị vô hiệu.\n" +
                "Hướng dẫn: Build DLL bằng CMake, sau đó copy vào src/main/resources/native/"
            );
            alert.showAndWait();
        });
    }

    // ==========================================================================
    // Helper UI builders
    // ==========================================================================

    private HBox buildLegend() {
        HBox legend = new HBox(20,
            buildLegendItem(COLOR_TRONG,   "✅ Trống"),
            buildLegendItem(COLOR_DADAT,   "🔴 Đã đặt"),
            buildLegendItem(COLOR_DANGDON, "🧹 Đang dọn")
        );
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.setPadding(new Insets(8, 24, 4, 24));
        return legend;
    }

    private HBox buildLegendItem(String color, String text) {
        Region colorBox = new Region();
        colorBox.setPrefSize(16, 16);
        colorBox.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 3;");

        Label label = new Label(text);
        label.setTextFill(Color.web("#ecf0f1"));
        label.setFont(Font.font("Segoe UI", 12));

        return new HBox(6, colorBox, label);
    }

    private Label buildNativeBadge() {
        boolean loaded = NativeBillingConnector.isLibraryLoaded();
        Label badge = new Label(loaded ? "⚡ Native: OK" : "⚠️ Native: MISSING");
        badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        badge.setPadding(new Insets(4, 10, 4, 10));
        badge.setStyle(
            "-fx-background-color: " + (loaded ? "#27ae60" : "#e67e22") + ";" +
            "-fx-background-radius: 12;" +
            "-fx-text-fill: white;"
        );
        return badge;
    }

    private void updateStatusBar(List<Phong> danhSachPhong) {
        long soTrong   = danhSachPhong.stream().filter(p -> "Trong".equals(p.getTrangthai())).count();
        long soDaDat   = danhSachPhong.stream().filter(p -> "DaDat".equals(p.getTrangthai())).count();
        long soDangDon = danhSachPhong.stream().filter(p -> "DangDon".equals(p.getTrangthai())).count();

        Platform.runLater(() -> statusLabel.setText(
            "Tổng: " + danhSachPhong.size() + " phòng  |  " +
            "✅ Trống: " + soTrong + "  |  " +
            "🔴 Đã đặt: " + soDaDat + "  |  " +
            "🧹 Đang dọn: " + soDangDon
        ));
    }

    private String formatGia(long gia) {
        return String.format("%,d", gia).replace(",", ".");
    }
}
