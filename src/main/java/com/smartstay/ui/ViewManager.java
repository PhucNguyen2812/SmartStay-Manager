package com.smartstay.ui;

import com.smartstay.db.PhongRepository;
import com.smartstay.jni.NativeBillingConnector;
import com.smartstay.model.Phong;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * ViewManager - Bộ định tuyến điều hướng giao diện (Router)
 * Đảm bảo ứng dụng chỉ sử dụng duy nhất một Stage (Window), thay thế Scene bên trong.
 */
public class ViewManager {

    private final Stage primaryStage;
    private final PhongRepository phongRepository;

    public ViewManager(Stage primaryStage, PhongRepository phongRepository) {
        this.primaryStage = primaryStage;
        this.phongRepository = phongRepository;
    }

    /**
     * Chuyển về màn hình Dashboard chính
     */
    public void showDashboard() {
        Platform.runLater(() -> {
            DashboardView dashboard = new DashboardView(this, phongRepository);
            Scene scene = dashboard.buildScene();
            primaryStage.setScene(scene);
            primaryStage.setTitle("🏨 SmartStay Manager v1.0 - Dashboard");
            primaryStage.show();
        });
    }

    /**
     * Chuyển sang màn hình tính hóa đơn (Billing)
     */
    public void showBilling(Phong phong) {
        Platform.runLater(() -> {
            BillingView billing = new BillingView(this, phong, phongRepository, new NativeBillingConnector());
            Scene scene = billing.buildScene();
            primaryStage.setScene(scene);
            primaryStage.setTitle("💳 Billing - " + phong.getTenphong());
            primaryStage.show();
        });
    }
}
