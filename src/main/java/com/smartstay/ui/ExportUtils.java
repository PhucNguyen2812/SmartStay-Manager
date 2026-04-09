package com.smartstay.ui;

import com.smartstay.model.Phong;
import javafx.concurrent.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility tĩnh phục vụ chức năng xuất báo cáo.
 */
public class ExportUtils {
    
    private static final Logger logger = LoggerFactory.getLogger(ExportUtils.class);

    public interface ExportCallback {
        void onSuccess(String pathStr);
        void onError(String errorMessage);
    }

    /**
     * Xuất dữ liệu hóa đơn ra định dạng CSV bằng NIO (chạy nền).
     *
     * @param phong đối tượng phòng
     * @param soNgay số ngày ở
     * @param hangThe hạng thẻ chọn ("Thường", "Silver", "Gold")
     * @param arrayResult kết quả mảng trả về từ C engine
     * @param callback hàm callback cập nhật UI
     */
    public static void exportCsvAsync(Phong phong, long soNgay, String hangThe, long[] arrayResult, ExportCallback callback) {
        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                // Tạo thư mục exports/ nếu chưa có
                Path exportDir = Paths.get("exports");
                if (!Files.exists(exportDir)) {
                    Files.createDirectories(exportDir);
                }

                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                String fileName = "HoaDon_" + phong.getMaphong() + "_" + timestamp + ".csv";
                Path filePath = exportDir.resolve(fileName);

                StringBuilder sb = new StringBuilder();
                sb.append("Tên Phòng,Loại Phòng,Hạng Thẻ,Số Ngày\n");
                sb.append(String.format("%s,%s,%s,%d\n", phong.getTenphong(), phong.getLoaiphong(), hangThe, soNgay));
                sb.append("\n");
                sb.append("Khoản Mục,Số Tiền (VND)\n");
                sb.append("Giá Cơ Bản,").append(arrayResult[5]).append("\n");
                sb.append("Phụ Thu Giờ Kiểm Tra Sớm (R1),").append(arrayResult[2]).append("\n");
                sb.append("Giảm Giá Hạng Thẻ (R2),").append(arrayResult[4]).append("\n");
                sb.append("Giảm Giá Dài Ngày (R3),").append(arrayResult[3]).append("\n");
                sb.append("Phụ Thu Cuối Tuần/Lễ (R4),").append(arrayResult[1]).append("\n");
                sb.append("Tổng Cộng,").append(arrayResult[0]).append("\n");

                Files.writeString(filePath, sb.toString(), StandardCharsets.UTF_8);
                logger.info("✅ Ghi file thành công: {}", filePath.toAbsolutePath());
                return filePath.toAbsolutePath().toString();
            }
        };

        task.setOnSucceeded(e -> callback.onSuccess(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            logger.error("❌ Lỗi xuất CSV: {}", ex.getMessage(), ex);
            callback.onError(ex.getMessage());
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }
}
