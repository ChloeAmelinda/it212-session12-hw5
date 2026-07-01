# Báo cáo Cải tiến Hệ thống (Improvement Summary)

Dưới đây là bảng so sánh và phân tích lợi ích mang lại sau khi thực hiện Refactor cho module Đăng ký mở tài khoản cơ bản dựa trên nguyên tắc SOLID và Clean Code.

## Phân tích Mã nguồn cũ (Code Smell / Technical Debt)
1. **Vi phạm Single Responsibility Principle (SRP):** Lớp `AccountServiceImpl` không chỉ chịu trách nhiệm lưu trữ logic cốt lõi (tạo số tài khoản, lưu DB) mà còn phải làm nhiệm vụ kiểm tra logic kinh doanh (validation CCCD). Theo thời gian, file service sẽ phình to thành một "God Class" cực kỳ dài và khó bảo trì.
2. **Exception Handling kém (Ném RuntimeException trực tiếp):** Lỗi tung ra `IllegalArgumentException` mà không được bắt tại cấp Controller, khiến cho kết quả trả về cho Client là trang HTML báo lỗi 500 mặc định của Spring hoặc chuỗi lỗi không chuẩn JSON, làm cho Frontend / Mobile App rất khó để map lỗi lên giao diện.
3. **Không có khả năng theo dõi / giám sát (Thiếu Logging):** Do thiếu SLF4J (Logback), hệ thống không lưu lại bất cứ lịch sử lỗi, request đầu vào hay tiến trình nào. Khi sự cố xảy ra trên môi trường Production, developer không có cách nào debug.

## Bảng So sánh Trước và Sau Refactor

| Tiêu chí | Trước khi Refactor (Bài 3) | Sau khi Refactor (Hiện tại) | Lợi ích đạt được (Improvement) |
|---|---|---|---|
| **Cấu trúc Validation** | Validation nghiệp vụ viết cứng ngay trong hàm `createAccount()` của Service. | Validation được tách riêng ra class `AccountValidator`. Service chỉ gọi `accountValidator.validateRegistration()`. | Tuân thủ nguyên tắc SRP (SOLID). Dễ dàng viết Unit Test độc lập cho phần validation, code service sạch sẽ, gọn gàng và dễ đọc hơn. |
| **Quản lý Ngoại lệ (Exception Handling)** | Tung Exception trực tiếp, không bắt (Catch). Payload báo lỗi do Spring Boot tự sinh ra phụ thuộc vào Server. | Áp dụng cấu trúc `@RestControllerAdvice` (`GlobalExceptionHandler`) bắt toàn bộ lỗi `BusinessException` và `@Valid`. | Client luôn luôn nhận được lỗi theo định dạng chuẩn JSON (`ErrorResponse`) với các trường như `timestamp`, `status`, `message`, `path`. Trải nghiệm UI/UX thân thiện. |
| **Giám sát & Ghi log (Logging)** | Hoàn toàn không có (Hộp đen trên Production). | Sử dụng `@Slf4j`, bổ sung `log.info` cho tiến trình chính và `log.error`/`log.warn` khi có lỗi. | Có khả năng Trace (truy vết lỗi), Debugging nhanh chóng và cho phép đưa dữ liệu lên các hệ thống giám sát như ELK / Kibana. |
| **Tính Tái sử dụng (Reusability)** | Không tái sử dụng được Exception và Validation. Code rải rác ở nhiều service. | `GlobalExceptionHandler` có thể bắt lỗi chung cho toàn bộ các controller khác sau này mà không cần code lại. | Giảm thiểu boilerplate code. Giúp dự án Scale (mở rộng thêm chức năng) dễ dàng và nhất quán. |

## Kết luận của Lead Developer
Phiên bản API sau khi Refactor đã đạt tiêu chuẩn dự án thực tế (Enterprise Grade), hoàn toàn sẵn sàng để deploy lên môi trường Production. Việc tách biệt các concern (Validation, Business Logic, Error Handling, Logging) giúp mã nguồn không chỉ dễ đọc, mà còn rất dễ kiểm thử (High Testability) và cực kỳ linh hoạt để bảo trì trong tương lai dài hạn.
