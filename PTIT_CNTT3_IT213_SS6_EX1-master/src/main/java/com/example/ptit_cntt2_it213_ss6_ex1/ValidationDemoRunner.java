package com.example.ptit_cntt2_it213_ss6_ex1;

import com.example.ptit_cntt2_it213_ss6_ex1.dto.TransferRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;

@Component
public class ValidationDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ValidationDemoRunner.class);
    private final Validator validator;

    public ValidationDemoRunner(Validator validator) {
        this.validator = validator;
    }

    @Override
    public void run(String... args) {
        log.info("================================================================================");
        log.info("  DEMO BÀI 1: KIỂM THỬ RÀNG BUỘC DỮ LIỆU DTO CHUYỂN KHOẢN (RikkeiPay Assistant)");
        log.info("================================================================================");

        // Trường hợp 1: Request không hợp lệ (Vi phạm các ràng buộc)
        log.info(">>> [KỊCH BẢN 1] Gửi Request KHÔNG HỢP LỆ (Dữ liệu sai & thiếu):");
        TransferRequest invalidReq = new TransferRequest(
                "",                         // senderAccountId trống
                "",                         // receiverAccountNumber trống
                "UNKNOWN_BANK",             // bankCode không hợp lệ
                new BigDecimal("5000"),     // amount <= 10,000 VND
                "Nội dung quá dài... " + "X".repeat(300) // description > 255 ký tự
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(invalidReq);
        log.warn("Cơ chế Validation đã phát hiện {} lỗi vi phạm:", violations.size());
        int index = 1;
        for (ConstraintViolation<TransferRequest> v : violations) {
            log.warn("  [{}] Trường '{}' (Giá trị='{}') -> Lỗi: {}",
                    index++, v.getPropertyPath(), v.getInvalidValue(), v.getMessage());
        }

        log.info("--------------------------------------------------------------------------------");

        // Trường hợp 2: Request hợp lệ
        log.info(">>> [KỊCH BẢN 2] Gửi Request HỢP LỆ:");
        TransferRequest validReq = new TransferRequest(
                "ACC-123456",
                "9876543210",
                "VCB",
                new BigDecimal("500000.00"),
                "Chuyen tien thanh toan hoa don an trua"
        );

        Set<ConstraintViolation<TransferRequest>> validViolations = validator.validate(validReq);
        if (validViolations.isEmpty()) {
            log.info("Request hợp lệ! Toàn bộ 5 trường dữ liệu vượt qua kiểm tra an toàn.");
            log.info("Sender: {}, Receiver: {}, Bank: {}, Amount: {} VND, Note: {}",
                    validReq.senderAccountId(), validReq.receiverAccountNumber(),
                    validReq.bankCode(), validReq.amount(), validReq.description());
        }
        log.info("================================================================================");
    }
}
