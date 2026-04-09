package com.smartstay.service;

import com.smartstay.db.DatPhongRepository;
import com.smartstay.db.PhongRepository;
import com.smartstay.db.ThanhVienRepository;
import com.smartstay.jni.NativeBillingConnector;
import com.smartstay.model.DatPhong;
import com.smartstay.model.Phong;
import com.smartstay.model.ThanhVien;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private PhongRepository phongRepository;

    @Mock
    private ThanhVienRepository thanhVienRepository;

    @Mock
    private DatPhongRepository datPhongRepository;

    @Mock
    private NativeBillingConnector billingConnector;

    private BillingService billingService;

    @BeforeEach
    void setUp() {
        billingService = new BillingService(phongRepository, thanhVienRepository, datPhongRepository, billingConnector);
    }

    @Test
    void testProcessCheckout_Success() {
        DatPhong datPhong = new DatPhong();
        datPhong.setMaphong(1);
        datPhong.setGiocheckin(LocalDateTime.of(2026, 3, 28, 8, 0));
        datPhong.setGiocheckout(LocalDateTime.of(2026, 3, 30, 8, 0));
        datPhong.setMathanhvien(10);

        Phong phong = new Phong();
        phong.setMaphong(1);
        phong.setGia(1000000L);

        ThanhVien tv = new ThanhVien();
        tv.setHangthe("Gold");

        when(phongRepository.findAll()).thenReturn(Collections.singletonList(phong));
        when(thanhVienRepository.findById(10)).thenReturn(Optional.of(tv));
        
        long[] mockResult = {2000000L, 0L, 0L, 0L, 200000L, 2000000L};
        when(billingConnector.calculateStepsSafe(1000000L, 2L, 8L, 2L, 1L, 0L))
            .thenReturn(mockResult);

        when(datPhongRepository.updateBillingResult(datPhong)).thenReturn(true);
        when(phongRepository.updateTrangthai(1, "Trong")).thenReturn(true);

        boolean result = billingService.processCheckout(datPhong);
        
        assertTrue(result);
        assertEquals(2000000L, datPhong.getTonghoadon());
        assertEquals("CheckedOut", datPhong.getTrangthai());
        verify(datPhongRepository, times(1)).updateBillingResult(datPhong);
        verify(phongRepository, times(1)).updateTrangthai(1, "Trong");
    }
}
