# Báo Cáo Thực Hành - Bài 1: Thiết Kế DTO & Ràng Buộc Dữ Liệu Giao Dịch Chuyển Khoản

**Hệ sinh thái nghiệp vụ**: RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)  
**Dự án**: `PTIT_CNTT2_IT213_SS6_EX1`  
**Công nghệ sử dụng**: Java 21/25, Spring Boot 4.1.0, Jakarta Bean Validation (`spring-boot-starter-validation`).

---

## 1. Bối Cảnh & Mục Tiêu

Trong phân hệ trợ lý ảo ngân hàng thông minh RikkeiPay Assistant, việc giao tiếp dữ liệu giữa AI Agent và hệ thống Core Banking đòi hỏi tính toàn vẹn và bảo mật cao. Khi mô hình ngôn ngữ lớn (LLM) trích xuất dữ liệu từ câu lệnh tự nhiên của khách hàng, các tham số bắt buộc phải được ánh xạ vào các đối tượng DTO chuẩn hóa và được áp dụng các quy tắc kiểm tra ràng buộc (Validation) nghiêm ngặt trước khi chuyển vào Core Banking xử lý.

---

## 2. Thiết Kế Mã Nguồn DTO & Ràng Buộc Dữ Liệu

### 2.1. DTO Yêu Cầu Chuyển Khoản: `TransferRequest`

`TransferRequest` được định nghĩa bằng Java Record nhằm đảm bảo tính bất biến (immutability), ngắn gọn và tương thích cao với cơ chế tạo JSON Schema của Spring AI.

Các ràng buộc Validation áp dụng:
1. **`senderAccountId`**: `@NotBlank` - ID tài khoản nguồn không được để trống hoặc chỉ chứa khoảng trắng.
2. **`receiverAccountNumber`**: `@NotBlank` và `@Pattern(regexp = "^[0-9]{6,20}$")` - Số tài khoản nhận phải chứa từ 6 đến 20 ký tự số.
3. **`bankCode`**: `@NotBlank` và `@Pattern(regexp = "^(VCB|TCB|MB|BIDV|CTG|ACB|VPB|TPB)$")` - Mã ngân hàng phải thuộc danh sách các ngân hàng được hỗ trợ.
4. **`amount`**: `@NotNull` và `@DecimalMin(value = "10000.01", inclusive = true)` - Số tiền chuyển khoản phải là kiểu `BigDecimal` để tránh mất mát độ chính xác của tiền tệ (floating-point precision issues) và bắt buộc phải lớn hơn **10,000 VND**.
5. **`description`**: `@Size(max = 255)` - Nội dung chuyển khoản tối đa 255 ký tự.

```java
package com.example.ptit_cntt2_it213_ss6_ex1.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Record đại diện cho yêu cầu chuyển khoản ngân hàng (TransferRequest).
 * Được cấu hình các Bean Validation Annotations để đảm bảo tính an toàn dữ liệu.
 */
public record TransferRequest(
        @JsonPropertyDescription("ID tài khoản nguồn của người dùng đang đăng nhập")
        @NotBlank(message = "ID tài khoản nguồn không được để trống")
        String senderAccountId,

        @JsonPropertyDescription("Số tài khoản người nhận")
        @NotBlank(message = "Số tài khoản nhận không được để trống")
        @Pattern(regexp = "^[0-9]{6,20}$", message = "Số tài khoản nhận phải từ 6 đến 20 chữ số")
        String receiverAccountNumber,

        @JsonPropertyDescription("Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB)")
        @NotBlank(message = "Mã ngân hàng nhận không được để trống")
        @Pattern(
                regexp = "^(VCB|TCB|MB|BIDV|CTG|ACB|VPB|TPB)$",
                message = "Mã ngân hàng nhận không hợp lệ. Các mã hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB"
        )
        String bankCode,

        @JsonPropertyDescription("Số tiền chuyển khoản (VND), phải lớn hơn 10,000 VND")
        @NotNull(message = "Số tiền chuyển khoản không được để trống")
        @DecimalMin(value = "10000.01", inclusive = true, message = "Số tiền chuyển khoản phải lớn hơn 10,000 VND")
        BigDecimal amount,

        @JsonPropertyDescription("Nội dung chuyển khoản")
        @Size(max = 255, message = "Nội dung chuyển khoản không được vượt quá 255 ký tự")
        String description
) {
}
```

---

### 2.2. DTO Kết Quả Giao Dịch: `TransferResponse`

`TransferResponse` đại diện cho phản hồi chuẩn hóa từ Core Banking sau khi thực thi giao dịch.

```java
package com.example.ptit_cntt2_it213_ss6_ex1.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * Record đại diện cho kết quả giao dịch chuyển khoản từ Core Banking (TransferResponse).
 */
public record TransferResponse(
        @JsonPropertyDescription("Mã giao dịch duy nhất được tạo bởi Core Banking")
        String transactionId,

        @JsonPropertyDescription("Trạng thái giao dịch: SUCCESS hoặc FAILED")
        String status,

        @JsonPropertyDescription("Thông báo chi tiết về kết quả giao dịch")
        String message
) {
}
```

---

## 3. Mã Nguồn Kiểm Thử Validation

### 3.1. Unit Test: `TransferValidationTest.java`

```java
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
        assertTrue(violations.isEmpty(), "Request hợp lệ không được có lỗi vi phạm");
    }

    @Test
    @DisplayName("Kiểm tra request KHÔNG HỢP LỆ - Vi phạm nhiều ràng buộc")
    void testInvalidTransferRequest() {
        TransferRequest invalidRequest = new TransferRequest(
                "",                             // senderAccountId trống
                "",                             // receiverAccountNumber trống
                "INVALID_BANK",                 // bankCode không nằm trong danh sách
                new BigDecimal("5000"),         // amount <= 10,000 VND
                "A".repeat(300)                 // description vượt quá 255 ký tự
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(invalidRequest);
        assertFalse(violations.isEmpty(), "Request không hợp lệ phải bị phát hiện lỗi");
        assertEquals(6, violations.size(), "Phải phát hiện đúng 6 lỗi vi phạm ràng buộc");
    }
}
```

---

## 4. Minh Chứng Chạy Thực Tế (Console Logs)

Khi thực thi kiểm thử và chạy ứng dụng, cơ chế Bean Validation phát hiện và chặn đứng toàn bộ các request không hợp lệ:

```text
================================================================================
  DEMO BÀI 1: KIỂM THỬ RÀNG BUỘC DỮ LIỆU DTO CHUYỂN KHOẢN (RikkeiPay Assistant)
================================================================================
>>> [KỊCH BẢN 1] Gửi Request KHÔNG HỢP LỆ (Dữ liệu sai & thiếu):
Cơ chế Validation đã phát hiện 6 lỗi vi phạm:
  [1] Trường 'senderAccountId' (Giá trị='') -> Lỗi: ID tài khoản nguồn không được để trống
  [2] Trường 'bankCode' (Giá trị='UNKNOWN_BANK') -> Lỗi: Mã ngân hàng nhận không hợp lệ. Các mã hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB
  [3] Trường 'receiverAccountNumber' (Giá trị='') -> Lỗi: Số tài khoản nhận phải từ 6 đến 20 chữ số
  [4] Trường 'receiverAccountNumber' (Giá trị='') -> Lỗi: Số tài khoản nhận không được để trống
  [5] Trường 'description' (Giá trị='Nội dung quá dài...') -> Lỗi: Nội dung chuyển khoản không được vượt quá 255 ký tự
  [6] Trường 'amount' (Giá trị='5000') -> Lỗi: Số tiền chuyển khoản phải lớn hơn 10,000 VND
--------------------------------------------------------------------------------
>>> [KỊCH BẢN 2] Gửi Request HỢP LỆ:
Request hợp lệ! Toàn bộ 5 trường dữ liệu vượt qua kiểm tra an toàn.
Sender: ACC-123456, Receiver: 9876543210, Bank: VCB, Amount: 500000.00 VND, Note: Chuyen tien thanh toan hoa don an trua
================================================================================
BUILD SUCCESSFUL
```

---

## 5. Kết Luận
- Hai Record `TransferRequest` và `TransferResponse` đã được thiết kế hoàn chỉnh, an toàn, sử dụng `BigDecimal` cho dữ liệu tiền tệ.
- Các annotation `@NotNull`, `@NotBlank`, `@DecimalMin`, `@Pattern`, `@Size` chặn đứng mọi dữ liệu không hợp lệ trước khi gửi vào Core Banking.
