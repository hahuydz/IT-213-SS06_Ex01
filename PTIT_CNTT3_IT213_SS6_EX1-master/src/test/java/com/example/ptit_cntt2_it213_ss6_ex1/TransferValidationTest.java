package com.example.ptit_cntt2_it213_ss6_ex1;

import com.example.ptit_cntt2_it213_ss6_ex1.dto.TransferRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class TransferValidationTest {

    private static Validator validator;

    @BeforeAll
    public static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("Kiểm tra request HỢP LỆ - không có lỗi validation")
    void testValidTransferRequest() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "987654321",
                "VCB",
                new BigDecimal("500000.00"),
                "Thanh toan tien an trua"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        System.out.println("==================================================");
        System.out.println("TEST 1: Request HỢP LỆ");
        System.out.println("Request: " + request);
        System.out.println("Số lỗi validation: " + violations.size());
        System.out.println("==================================================");

        assertTrue(violations.isEmpty(), "Request hợp lệ không được có lỗi vi phạm");
    }

    @Test
    @DisplayName("Kiểm tra request KHÔNG HỢP LỆ - Vi phạm nhiều ràng buộc (Số tiền <= 10.000, Mã ngân hàng sai, Thiếu thông tin)")
    void testInvalidTransferRequest() {
        TransferRequest invalidRequest = new TransferRequest(
                "",                             // senderAccountId trống
                "",                             // receiverAccountNumber trống
                "INVALID_BANK",                 // bankCode không nằm trong danh sách
                new BigDecimal("5000"),         // amount <= 10,000 VND
                "A".repeat(300)                 // description vượt quá 255 ký tự
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(invalidRequest);

        System.out.println("==================================================");
        System.out.println("TEST 2: Request KHÔNG HỢP LỆ (Bị chặn đứng bởi Validation)");
        System.out.println("Số lượng lỗi vi phạm phát hiện: " + violations.size());
        System.out.println("Chi tiết các lỗi:");
        int index = 1;
        for (ConstraintViolation<TransferRequest> v : violations) {
            System.out.printf(" [%d] Thuộc tính: '%s' | Giá trị không hợp lệ: '%s' | Thông báo: %s%n",
                    index++, v.getPropertyPath(), v.getInvalidValue(), v.getMessage());
        }
        System.out.println("==================================================");

        assertFalse(violations.isEmpty(), "Request không hợp lệ phải bị phát hiện lỗi");
        assertEquals(6, violations.size(), "Phải phát hiện đúng 6 lỗi vi phạm ràng buộc (senderAccountId, bankCode, receiverAccountNumber (2 lỗi), description, amount)");
    }

    @Test
    @DisplayName("Kiểm tra biên số tiền: 10,000 VND (Không hợp lệ - Yêu cầu > 10,000 VND)")
    void testAmountBoundaryAt10000() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "987654321",
                "TCB",
                new BigDecimal("10000.00"), // 10,000 VND -> không hợp lệ vì yêu cầu > 10,000
                "Chuyen tien toi thieu"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        System.out.println("==================================================");
        System.out.println("TEST 3: Kiểm tra biên số tiền (10,000 VND)");
        for (ConstraintViolation<TransferRequest> v : violations) {
            System.out.printf(" - Thuộc tính: %s | Lỗi: %s%n", v.getPropertyPath(), v.getMessage());
        }
        System.out.println("==================================================");

        assertEquals(1, violations.size());
        assertEquals("amount", violations.iterator().next().getPropertyPath().toString());
    }
}
