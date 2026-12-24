package com.example.mini_ecommerce.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    // AUTH
    AUTH_001("AUTH_001", HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"),
    AUTH_002("AUTH_002", HttpStatus.UNAUTHORIZED, "Token hết hạn hoặc không hợp lệ"),
    AUTH_003("AUTH_003", HttpStatus.CONFLICT, "Email đã được sử dụng"),
    AUTH_004("AUTH_004", HttpStatus.FORBIDDEN, "Không có quyền truy cập"),
    AUTH_005("AUTH_005", HttpStatus.TOO_MANY_REQUESTS, "Tài khoản tạm khóa do đăng nhập sai quá nhiều lần"),

    // PRODUCT / CATALOG / IMAGE
    PRD_001("PRD_001", HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm hoặc biến thể"),
    PRD_002("PRD_002", HttpStatus.CONFLICT, "SKU đã tồn tại"),
    PRD_003("PRD_003", HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"),
    PRD_004("PRD_004", HttpStatus.CONFLICT, "Tên hoặc slug đã tồn tại"),
    PRD_010("PRD_010", HttpStatus.PAYLOAD_TOO_LARGE, "Dung lượng ảnh vượt quá giới hạn"),
    PRD_011("PRD_011", HttpStatus.BAD_REQUEST, "Định dạng ảnh không được hỗ trợ"),
    PRD_012("PRD_012", HttpStatus.BAD_REQUEST, "Sản phẩm đã đạt tối đa 8 ảnh"),

    // CART
    CRT_001("CRT_001", HttpStatus.BAD_REQUEST, "Giỏ hàng trống"),
    CRT_002("CRT_002", HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"),

    // INVENTORY
    INV_001("INV_001", HttpStatus.CONFLICT, "Không đủ hàng"),
    INV_002("INV_002", HttpStatus.CONFLICT, "Tồn kho đang bận hoặc hết hàng, vui lòng thử lại"),

    // ORDER
    ORD_001("ORD_001", HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"),
    ORD_003("ORD_003", HttpStatus.CONFLICT, "Chuyển trạng thái đơn hàng không hợp lệ"),

    // PAYMENT
    PAY_001("PAY_001", HttpStatus.BAD_REQUEST, "Chữ ký thanh toán không hợp lệ"),
    PAY_002("PAY_002", HttpStatus.BAD_REQUEST, "Số tiền thanh toán không khớp"),
    PAY_003("PAY_003", HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch thanh toán"),
    PAY_004("PAY_004", HttpStatus.CONFLICT, "Đơn hàng sắp hết hạn giữ hàng, không thể tạo link thanh toán mới"),

    // VOUCHER
    VCH_001("VCH_001", HttpStatus.BAD_REQUEST, "Voucher đã hết hạn hoặc chưa đến thời gian áp dụng"),
    VCH_002("VCH_002", HttpStatus.CONFLICT, "Voucher đã hết lượt sử dụng"),
    VCH_003("VCH_003", HttpStatus.BAD_REQUEST, "Đơn hàng chưa đạt giá trị tối thiểu để áp dụng voucher"),
    VCH_004("VCH_004", HttpStatus.NOT_FOUND, "Voucher không tồn tại"),
    VCH_005("VCH_005", HttpStatus.BAD_REQUEST, "Bạn đã sử dụng hết lượt voucher này"),
    VCH_006("VCH_006", HttpStatus.BAD_REQUEST, "Voucher không áp dụng cho sản phẩm trong giỏ hàng"),

    // COMMON / SYSTEM
    REQ_001("REQ_001", HttpStatus.BAD_REQUEST, "Dữ liệu đầu vào không hợp lệ"),
    SYS_001("SYS_001", HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống");

    private final String code;
    private final HttpStatus status;
    private final String defaultTitle;

    ErrorCode(String code, HttpStatus status, String defaultTitle) {
        this.code = code;
        this.status = status;
        this.defaultTitle = defaultTitle;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultTitle() {
        return defaultTitle;
    }
}
