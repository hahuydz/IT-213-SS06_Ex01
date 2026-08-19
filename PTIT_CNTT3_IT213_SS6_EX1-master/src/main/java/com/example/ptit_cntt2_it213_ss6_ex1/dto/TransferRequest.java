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
