## B.2. Blueprint API

Tạo file docs/blueprint-api.md, liệt kê toàn bộ endpoint dự kiến cho cả hệ thống, kể cả các buổi sau (giúp sinh viên có bức tranh tổng thể ngay từ đầu).

### auth-service (cổng 8081, tiền tố khi qua Gateway: /api/auth)

| Method | Endpoint | Mô tả | Yêu cầu |
| :--- | :--- | :--- | :--- |
| POST | /auth/login | Đăng nhập, trả về JWT | Public |
| POST | /auth/register | (tuỳ chọn) Đăng ký tài khoản | Public |

<br>

### course-service (cổng 8082, tiền tố: /api/courses)

| Method | Endpoint | Mô tả | Yêu cầu |
| :--- | :--- | :--- | :--- |
| GET | /courses | Danh sách, có search + phân trang | Public |
| GET | /courses/{id} | Chi tiết 1 môn học | Public |
| POST | /courses | Thêm môn học | ADMIN |
| PUT | /courses/{id} | Sửa môn học | ADMIN |
| DELETE | /courses/{id} | Xoá môn học | ADMIN |

<br>

### API nội bộ (chỉ gọi từ registration-service, KHÔNG lộ ra Gateway cho Frontend)

| Method | Endpoint | Mô tả |
| :--- | :--- | :--- |
| PATCH | /internal/courses/{id}/reserve-seat | Kiểm tra còn chỗ, trừ soChoConLai (transactional) |
| PATCH | /internal/courses/{id}/release-seat | Hoàn trả 1 chỗ khi huỷ đăng ký |

<br>

### registration-service (cổng 8083, tiền tố: /api/registrations)

| Method | Endpoint | Mô tả | Yêu cầu |
| :--- | :--- | :--- | :--- |
| POST | /registrations | Đăng ký học phần (gọi ngầm sang course-service) | STUDENT |
| GET | /registrations/my | Danh sách đăng ký của tôi | STUDENT |
| DELETE | /registrations/{id} | Huỷ đăng ký (gọi ngầm release-seat) | STUDENT/ADMIN |

<br>

### API qua Gateway

| Service | Endpoint nội bộ | Endpoint qua Gateway |
| :--- | :--- | :--- |
| auth-service | /auth/login | /api/auth/login |
| auth-service | /auth/register | /api/auth/register |
| course-service | /courses | /api/courses |
| course-service | /courses/{id} | /api/courses/{id} |
| registration-service | /registrations | /api/registrations |
| registration-service | /registrations/my | /api/registrations/my |
| registration-service | /registrations/{id} | /api/registrations/{id} |
| course-service | /internal/courses/{id}/reserve-seat | KHÔNG expose qua Gateway |
| course-service | /internal/courses/{id}/release-seat | KHÔNG expose qua Gateway |

<br>

### Quy tắc Authentication & Authorization

| API | Quyền / Cơ chế |
| :--- | :--- |
| POST /api/auth/login | Public |
| POST /api/auth/register | Public |
| GET /api/courses | Public |
| GET /api/courses/{id} | Public |
| POST /api/courses | JWT + ADMIN |
| PUT /api/courses/{id} | JWT + ADMIN |
| DELETE /api/courses/{id} | JWT + ADMIN |
| POST /api/registrations | JWT + STUDENT |
| GET /api/registrations/my | JWT + STUDENT |
| DELETE /api/registrations/{id} | JWT + STUDENT/ADMIN |
| /internal/courses/** | Chỉ registration-service gọi trực tiếp |

<br>

### Giao tiếp liên-service

| Service gọi | Service được gọi | Method | Endpoint | Mục đích |
| :--- | :--- | :--- | :--- | :--- |
| registration-service | course-service | PATCH | /internal/courses/{id}/reserve-seat | Giữ chỗ trước khi lưu Registration |
| registration-service | course-service | PATCH | /internal/courses/{id}/release-seat | Hoàn trả chỗ khi huỷ đăng ký |

<br>

### Luồng chính của API

| Luồng | Các bước |
| :--- | :--- |
| Đăng nhập | Frontend → Gateway → auth-service → JWT |
| Xem Course | Frontend → Gateway → course-service |
| Thêm/Sửa/Xoá Course | Frontend → Gateway → JWT → course-service |
| Đăng ký học phần | Frontend → Gateway → registration-service → course-service reserve-seat → lưu Registration |
| Huỷ đăng ký | Frontend → Gateway → registration-service → course-service release-seat → cập nhật Registration |
| Partner xem Course | Partner → Gateway → API Key → course-service |

<br>

### Ghi chú

Blueprint này được xây dựng từ thiết kế tổng thể ở Buổi 1 và được tinh chỉnh khi triển khai các buổi sau.

- Buổi 2 hoàn thiện CRUD Course.
- Buổi 3 bổ sung search + phân trang và API nội bộ reserve-seat / release-seat, đồng thời tạo registration-service.
- Buổi 4 bổ sung Gateway, JWT, phân quyền ADMIN/STUDENT và API Key cho Partner.
- Buổi 5 Frontend chỉ gọi API thông qua Gateway, không gọi trực tiếp các service backend.