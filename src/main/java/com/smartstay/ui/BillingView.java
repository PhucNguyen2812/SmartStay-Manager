package com.smartstay.ui;

import com.smartstay.jni.NativeBillingConnector;
import com.smartstay.model.Phong;
import com.smartstay.db.PhongRepository;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.concurrent.Task;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * BillingView - Màn hình tính hóa đơn Step-by-Step.
 *
 * Hiển thị từng bước áp dụng Business Rules R1-R4 theo dạng lũy kế (Compounded).
 * Nhận roomId từ DashboardView khi click card.
 */
public class BillingView {

    private static final Logger logger = LoggerFactory.getLogger(BillingView.class);

    private final ViewManager viewManager;
    private final Phong phong;
    private final NativeBillingConnector connector;

    // Input fields
    private Spinner<Integer> spnSoNgay;
    private Spinner<Integer> spnGioCheckin;
    private ComboBox<String> cmbHangThe;
    private CheckBox chkCuoiTuan;
    private CheckBox chkNgayLe;

    // Result display
    private VBox stepResultPane;
    private Label lblTongHoaDon;
    private Button btnTraPhong;

    // Last calculation result (for exporting)
    private long[] lastResult = null;

    private final PhongRepository phongRepository;

    public BillingView(ViewManager viewManager, Phong phong, PhongRepository phongRepository, NativeBillingConnector connector) {
        this.viewManager = viewManager;
        this.phong = phong;
        this.phongRepository = phongRepository;
        this.connector = connector;
    }

    // ==========================================================================
    // Build Scene
    // ==========================================================================

    public Scene buildScene() {
        // --- Header ---
        Button btnBack = new Button("⬅ Quay Lại");
        btnBack.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-font-weight: bold;");
        btnBack.setOnAction(e -> viewManager.showDashboard());

        Label title = new Label("💳 Tính Hóa Đơn - " + phong.getTenphong());
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        title.setTextFill(Color.WHITE);

        Label roomInfo = new Label(
            phong.getLoaiphong() + " | Giá cơ bản: " + formatGia(phong.getGia()) + " ₫/đêm"
        );
        roomInfo.setFont(Font.font("Segoe UI", 13));
        roomInfo.setTextFill(Color.web("#bdc3c7"));

        VBox headerText = new VBox(4, title, roomInfo);
        HBox header = new HBox(16, btnBack, headerText);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 16, 24));
        header.setStyle("-fx-background-color: #1a252f;");

        // --- Form inputs ---
        GridPane form = buildInputForm();

        // --- Nút tính ---
        Button btnCalculate = new Button("⚡ Tính Hóa Đơn");
        btnCalculate.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        btnCalculate.setPrefWidth(200);
        btnCalculate.setStyle(
            "-fx-background-color: #2980b9; -fx-text-fill: white; " +
            "-fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        );
        btnCalculate.setOnAction(e -> onCalculate());
        btnCalculate.setOnMouseEntered(e -> btnCalculate.setStyle(
            "-fx-background-color: #3498db; -fx-text-fill: white; " +
            "-fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        ));
        btnCalculate.setOnMouseExited(e -> btnCalculate.setStyle(
            "-fx-background-color: #2980b9; -fx-text-fill: white; " +
            "-fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        ));

        HBox btnBar = new HBox(12, btnCalculate);
        btnBar.setAlignment(Pos.CENTER);
        btnBar.setPadding(new Insets(12, 0, 12, 0));

        // -- Nút Trả Phòng (Chỉ sáng lên khi đã tính mảng bill) --
        btnTraPhong = new Button("🗝️ Trả phòng & Xuất Excel");
        btnTraPhong.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        btnTraPhong.setPrefWidth(220);
        btnTraPhong.setStyle(
            "-fx-background-color: #e67e22; -fx-text-fill: white; " +
            "-fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        );
        btnTraPhong.setOnAction(e -> doTraPhong());
        btnTraPhong.setOnMouseEntered(e -> btnTraPhong.setStyle(
            "-fx-background-color: #d35400; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        ));
        btnTraPhong.setOnMouseExited(e -> btnTraPhong.setStyle(
            "-fx-background-color: #e67e22; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;"
        ));
        btnTraPhong.setDisable(true);

        btnBar.getChildren().add(btnTraPhong);

        // --- Step-by-Step result pane ---
        stepResultPane = new VBox(8);
        stepResultPane.setPadding(new Insets(0, 24, 0, 24));

        // --- Tổng hóa đơn ---
        lblTongHoaDon = new Label("Tổng hóa đơn: --- ₫");
        lblTongHoaDon.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        lblTongHoaDon.setTextFill(Color.web("#f1c40f"));
        lblTongHoaDon.setPadding(new Insets(16, 24, 16, 24));

        Separator separator = new Separator();
        separator.setPadding(new Insets(8, 24, 0, 24));

        // --- Native warning ---
        Label nativeStatus = buildNativeStatusBanner();

        // --- Root ---
        VBox root = new VBox(0, header, nativeStatus);
        
        if ("Trong".equals(phong.getTrangthai())) {
            VBox actionBox = createActionBox("Phòng hiện đang TRỐNG.", "🔑 Nhận phòng (Đổi sang Đã đặt)", "DaDat", "#3498db");
            root.getChildren().add(actionBox);
        } else if ("DangDon".equals(phong.getTrangthai())) {
            VBox actionBox = createActionBox("Phòng hiện đang DỌN DẸP.", "✨ Hoàn tất dọn dẹp (Đổi sang Trống)", "Trong", "#27ae60");
            root.getChildren().add(actionBox);
        } else {
            // "DaDat" hoặc trạng thái khác thì hiện form tính tiền
            root.getChildren().addAll(form, btnBar, separator, stepResultPane, lblTongHoaDon);
        }

        root.setStyle("-fx-background-color: #2c3e50;");

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #2c3e50; -fx-background-color: #2c3e50;");

        return new Scene(scroll, 520, 680);
    }

    // ==========================================================================
    // Form builder
    // ==========================================================================

    private GridPane buildInputForm() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(20, 24, 8, 24));

        // Số ngày
        spnSoNgay = new Spinner<>(1, 90, 1);
        spnSoNgay.setEditable(true);
        spnSoNgay.setPrefWidth(120);

        // Giờ check-in (0-23)
        spnGioCheckin = new Spinner<>(0, 23, LocalTime.now().getHour());
        spnGioCheckin.setEditable(true);
        spnGioCheckin.setPrefWidth(120);

        // Hạng thẻ
        cmbHangThe = new ComboBox<>();
        cmbHangThe.getItems().addAll("Thường", "Silver", "Gold");
        cmbHangThe.setValue("Thường");
        cmbHangThe.setPrefWidth(140);

        // Cuối tuần / Ngày lễ
        chkCuoiTuan = new CheckBox("Cuối tuần (Thứ 7, CN)");
        chkCuoiTuan.setTextFill(Color.web("#ecf0f1"));
        chkNgayLe = new CheckBox("Ngày lễ");
        chkNgayLe.setTextFill(Color.web("#ecf0f1"));

        // Tự động detect cuối tuần
        LocalDateTime now = LocalDateTime.now();
        int dow = now.getDayOfWeek().getValue();
        chkCuoiTuan.setSelected(dow == 6 || dow == 7);

        // Layout
        grid.add(makeLabel("Số ngày lưu trú:"),  0, 0);
        grid.add(spnSoNgay,                        1, 0);
        grid.add(makeLabel("Giờ check-in (0-23):"), 0, 1);
        grid.add(spnGioCheckin,                     1, 1);
        grid.add(makeLabel("Hạng thẻ thành viên:"), 0, 2);
        grid.add(cmbHangThe,                        1, 2);
        grid.add(chkCuoiTuan,                       0, 3, 2, 1);
        grid.add(chkNgayLe,                         0, 4, 2, 1);

        return grid;
    }

    // ==========================================================================
    // Calculate Handler
    // ==========================================================================

    private void onCalculate() {
        stepResultPane.getChildren().clear();

        // Java-side sanitization
        long giaCoban   = phong.getGia();
        long soNgay     = spnSoNgay.getValue();
        long gioCheckin = spnGioCheckin.getValue();
        long maHangThe  = switch (cmbHangThe.getValue()) {
            case "Silver" -> 1L;
            case "Gold"   -> 2L;
            default       -> 0L;
        };
        long laCuoiTuan = chkCuoiTuan.isSelected() ? 1L : 0L;
        long laNgayLe   = chkNgayLe.isSelected()   ? 1L : 0L;

        if (!NativeBillingConnector.isLibraryLoaded()) {
            showStep("❌ Lỗi", "Native library chưa được nạp. Không thể tính toán.", "#e74c3c");
            lblTongHoaDon.setText("Không thể tính (DLL thiếu)");
            return;
        }

        lblTongHoaDon.setText("Đang tính toán...");

        Task<long[]> calculateTask = new Task<>() {
            @Override
            protected long[] call() throws Exception {
                logger.info("📡 Gửi yêu cầu tính toán Billing xuống C Engine (JNI)...");
                return connector.calculateStepsSafe(
                    giaCoban, soNgay, gioCheckin, maHangThe, laCuoiTuan, laNgayLe
                );
            }
        };

        calculateTask.setOnSucceeded(event -> {
            long[] result = calculateTask.getValue();
            Platform.runLater(() -> {
                stepResultPane.getChildren().clear();
                // Hiển thị từng bước
                showStep("📌 Bước 1 - Giá cơ bản",
                    String.format("%s ₫/đêm × %d đêm = %s ₫", formatGia(giaCoban), soNgay, formatGia(result[5])),
                    "#3498db");

                if (result[2] != 0) {
                    showStep("⏰ Bước 2 - Phụ thu R1 (Check-in sớm)",
                        "+ " + formatGia(result[2]) + " ₫  (" + getR1Label(gioCheckin) + ")",
                        "#e67e22");
                }

                if (result[4] != 0) {
                    showStep("🌟 Bước 3 - Giảm giá R2 (Thành viên " + cmbHangThe.getValue() + ")",
                        "- " + formatGia(result[4]) + " ₫",
                        "#27ae60");
                }

                if (result[3] != 0) {
                    showStep("📅 Bước 4 - Giảm giá R3 (Lưu trú " + soNgay + " đêm)",
                        "- " + formatGia(result[3]) + " ₫",
                        "#27ae60");
                }

                if (result[1] != 0) {
                    showStep("🔥 Bước 5 - Phụ thu R4 (Cao điểm)",
                        "+ " + formatGia(result[1]) + " ₫",
                        "#e74c3c");
                }

                lblTongHoaDon.setText("💰 Tổng hóa đơn: " + formatGia(result[0]) + " ₫");
                logger.info("✅ Tính xong hóa đơn phòng {}: {} ₫", phong.getMaphong(), result[0]);
                
                // Lưu result và kích hoạt nút Tra Phong
                lastResult = result;
                if (btnTraPhong != null) btnTraPhong.setDisable(false);
            });
        });

        calculateTask.setOnFailed(event -> {
            Throwable ex = calculateTask.getException();
            logger.error("❌ Lỗi tính hóa đơn: {}", ex.getMessage(), ex);
            Platform.runLater(() -> {
                showStep("❌ Lỗi", ex.getMessage(), "#e74c3c");
                lblTongHoaDon.setText("Lỗi tính toán");
            });
        });

        Thread thread = new Thread(calculateTask);
        thread.setDaemon(true);
        thread.start();
    }

    // ==========================================================================
    // Trả phòng & Export CSV Handler
    // ==========================================================================

    private void doTraPhong() {
        if (lastResult == null) return;

        btnTraPhong.setText("Đang xử lý...");
        btnTraPhong.setDisable(true);

        long soNgay = spnSoNgay.getValue();
        String hangThe = cmbHangThe.getValue();

        // Cập nhật Database trước tiên
        Task<Boolean> updateTask = new Task<>() {
            @Override
            protected Boolean call() {
                return phongRepository.updateTrangthai(phong.getMaphong(), "DangDon");
            }
        };

        updateTask.setOnSucceeded(e -> {
            if (updateTask.getValue() != null && updateTask.getValue()) {
                phong.setTrangthai("DangDon");

                // Sau khi chuyển trạng thái thành công, sẽ xuất CSV ngầm
                ExportUtils.exportCsvAsync(phong, soNgay, hangThe, lastResult, new ExportUtils.ExportCallback() {
                    @Override
                    public void onSuccess(String pathStr) {
                        Platform.runLater(() -> {
                            Alert alert = new Alert(Alert.AlertType.INFORMATION);
                            alert.setTitle("Thanh toán thành công");
                            alert.setHeaderText("Đã trả phòng & lưu biên lai CSV");
                            alert.setContentText("Phòng " + phong.getTenphong() + " đã chuyển sang Đang dọn.\n" +
                                                 "File hóa đơn: " + pathStr);
                            alert.showAndWait();
                            viewManager.showDashboard();
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Platform.runLater(() -> {
                            btnTraPhong.setText("🗝️ Trả phòng & Xuất Excel");
                            btnTraPhong.setDisable(false);
                            showStep("❌ Lỗi Ghi File", "Không thể ghi tệp CSV hóa đơn: " + errorMessage, "#e74c3c");
                        });
                    }
                });
            } else {
                Platform.runLater(() -> {
                    btnTraPhong.setText("🗝️ Trả phòng & Xuất Excel");
                    btnTraPhong.setDisable(false);
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Lỗi Database");
                    alert.setHeaderText("Không thể cập nhật trạng thái phòng!");
                    alert.showAndWait();
                });
            }
        });

        // Bắt lỗi Task
        updateTask.setOnFailed(e -> {
            Platform.runLater(() -> {
                btnTraPhong.setText("🗝️ Trả phòng & Xuất Excel");
                btnTraPhong.setDisable(false);
                showStep("❌ Lỗi DB", "Lỗi kết nối cơ sở dữ liệu.", "#e74c3c");
            });
        });

        Thread t = new Thread(updateTask);
        t.setDaemon(true);
        t.start();
    }

    // ==========================================================================
    // Helper methods
    // ==========================================================================

    private void doChangeRoomStatus(String newStatus) {
        Task<Boolean> updateTask = new Task<>() {
            @Override
            protected Boolean call() {
                return phongRepository.updateTrangthai(phong.getMaphong(), newStatus);
            }
        };

        updateTask.setOnSucceeded(e -> {
            if (updateTask.getValue() != null && updateTask.getValue()) {
                phong.setTrangthai(newStatus);
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Thành công");
                    alert.setHeaderText("Đã cập nhật trạng thái phòng");
                    alert.setContentText("Phòng " + phong.getTenphong() + " đã chuyển sang: " + newStatus);
                    alert.showAndWait();
                    viewManager.showDashboard();
                });
            } else {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Lỗi");
                    alert.setHeaderText("Không thể cập nhật trạng thái");
                    alert.showAndWait();
                });
            }
        });

        Thread t = new Thread(updateTask);
        t.setDaemon(true);
        t.start();
    }

    private VBox createActionBox(String msg, String btnText, String targetStatus, String colorHex) {
        Label lblMsg = new Label(msg);
        lblMsg.setFont(Font.font("Segoe UI", 16));
        lblMsg.setTextFill(Color.web("#bdc3c7"));

        Button btnAction = new Button(btnText);
        btnAction.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        btnAction.setStyle("-fx-background-color: " + colorHex + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 10 20; -fx-cursor: hand;");
        btnAction.setOnAction(e -> doChangeRoomStatus(targetStatus));

        VBox box = new VBox(20, lblMsg, btnAction);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(60, 20, 20, 20));
        return box;
    }

    private void showStep(String title, String detail, String color) {
        Label lbl = new Label(title + "\n   " + detail);
        lbl.setFont(Font.font("Segoe UI", 13));
        lbl.setTextFill(Color.web(color));
        lbl.setWrapText(true);
        lbl.setStyle(
            "-fx-background-color: rgba(255,255,255,0.05);" +
            "-fx-background-radius: 6;" +
            "-fx-padding: 8 12;"
        );
        stepResultPane.getChildren().add(lbl);
    }

    private Label buildNativeStatusBanner() {
        boolean loaded = NativeBillingConnector.isLibraryLoaded();
        Label banner = new Label(
            loaded ? "⚡ C Engine: Sẵn sàng" : "⚠️ C Engine: DLL chưa được nạp - Tính toán sẽ thất bại"
        );
        banner.setFont(Font.font("Segoe UI", 12));
        banner.setTextFill(Color.WHITE);
        banner.setPadding(new Insets(6, 24, 6, 24));
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setStyle("-fx-background-color: " + (loaded ? "#27ae60" : "#e74c3c") + ";");
        return banner;
    }

    private Label makeLabel(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Segoe UI", 13));
        lbl.setTextFill(Color.web("#ecf0f1"));
        return lbl;
    }

    private String getR1Label(long gioCheckin) {
        if (gioCheckin < 6)  return "Trước 6:00 AM → +100%";
        if (gioCheckin < 10) return "6:00–10:00 AM → +50%";
        return "Không áp dụng";
    }

    private String formatGia(long gia) {
        return String.format("%,d", gia).replace(",", ".");
    }
}
