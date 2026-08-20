# Thiết kế biên giới Service

## 1. Danh sách Service

| Service | Cổng | Database | Trách nhiệm chính |
| :--- | :--- | :--- | :--- |
| api-gateway | 8080 | (không có DB) | Điểm vào duy nhất, định tuyến, xác thực sơ bộ, CORS |
| auth-service | 8081 | auth_db | Quản lý User, Student, đăng nhập, sinh/xác thực JWT |
| course-service | 8082 | course_db | Quản lý Course, tìm kiếm, phân trang, quản lý số chỗ |
| registration-service | 8083 | registration_db | Quản lý Registration, gọi sang course-service để đăng ký |

<br>

## 2. Nguyên tắc sở hữu dữ liệu (Data Ownership)

- Mỗi service có DATABASE RIÊNG, KHÔNG service nào được truy cập trực tiếp DB của service khác.
- Muốn lấy/thay đổi dữ liệu của service khác → PHẢI gọi REST API sang service đó.
- registration-service KHÔNG có bảng Course, chỉ lưu `courseId` kiểu số, không có khoá ngoại thật.
- course-service là service sở hữu dữ liệu Course và `soChoConLai`.
- registration-service là service sở hữu dữ liệu Registration.
- auth-service là service sở hữu dữ liệu User/Student và thông tin phục vụ xác thực.
- api-gateway không sở hữu database nghiệp vụ.

### Data Ownership cụ thể

| Dữ liệu | Service sở hữu | Service khác được truy cập bằng |
| :--- | :--- | :--- |
| User / Student | auth-service | REST API |
| JWT / thông tin xác thực | auth-service | JWT |
| Course | course-service | REST API |
| soChoToiDa | course-service | REST API |
| soChoConLai | course-service | REST API |
| Registration | registration-service | REST API |
| courseId trong Registration | registration-service | Giá trị tham chiếu, không phải FK DB |

<br>

## 3. Bảng định tuyến Gateway (dự kiến)

| Route | Forward tới | Ghi chú |
| :--- | :--- | :--- |
| /api/auth/** | http://localhost:8081 | Public (login), phần còn lại cần JWT |
| /api/courses/** | http://localhost:8082 | GET public, POST/PUT/DELETE cần role ADMIN |
| /api/registrations/** | http://localhost:8083 | Cần JWT (STUDENT/ADMIN) |
| /api/public/courses | http://localhost:8082 | Dùng API Key, dành cho đối tác ngoài |

<br>

## 4. Biên giới API công khai và API nội bộ

### API công khai

| Service | Endpoint | Được gọi bởi |
| :--- | :--- | :--- |
| auth-service | /auth/login | Frontend / Client |
| auth-service | /auth/register | Frontend / Client |
| course-service | /courses | Frontend / Client qua Gateway |
| course-service | /courses/{id} | Frontend / Client qua Gateway |
| course-service | POST /courses | Frontend/Admin qua Gateway |
| course-service | PUT /courses/{id} | Frontend/Admin qua Gateway |
| course-service | DELETE /courses/{id} | Frontend/Admin qua Gateway |
| registration-service | /registrations | Frontend qua Gateway |
| registration-service | /registrations/my | Frontend qua Gateway |
| registration-service | /registrations/{id} | Frontend qua Gateway |

### API nội bộ

| Service | Endpoint | Được gọi bởi | Qua Gateway |
| :--- | :--- | :--- | :--- |
| course-service | /internal/courses/{id}/reserve-seat | registration-service | KHÔNG |
| course-service | /internal/courses/{id}/release-seat | registration-service | KHÔNG |

<br>

## 5. Biên giới giữa registration-service và course-service

registration-service KHÔNG truy cập trực tiếp `course_db`.

Khi sinh viên đăng ký:

| Bước | Service | Hoạt động |
| :--- | :--- | :--- |
| 1 | Client | Gửi POST /api/registrations |
| 2 | api-gateway | Định tuyến sang registration-service |
| 3 | registration-service | Kiểm tra đăng ký trùng |
| 4 | registration-service | Gọi PATCH /internal/courses/{id}/reserve-seat |
| 5 | course-service | Kiểm tra số chỗ còn lại |
| 6 | course-service | Trừ `soChoConLai` |
| 7 | registration-service | Lưu Registration |
| 8 | Client | Nhận kết quả |

Khi huỷ đăng ký:

| Bước | Service | Hoạt động |
| :--- | :--- | :--- |
| 1 | Client | Gửi DELETE /api/registrations/{id} |
| 2 | api-gateway | Định tuyến sang registration-service |
| 3 | registration-service | Tìm Registration |
| 4 | registration-service | Gọi PATCH /internal/courses/{id}/release-seat |
| 5 | course-service | Hoàn trả 1 chỗ |
| 6 | registration-service | Cập nhật trạng thái Registration thành DA_HUY |
| 7 | Client | Nhận kết quả |

<br>

## 6. Biên giới của course-service

| Thành phần | Thuộc course-service | Không thuộc course-service |
| :--- | :--- | :--- |
| Course | Có | |
| `tenMonHoc` | Có | |
| `soTinChi` | Có | |
| `soChoToiDa` | Có | |
| `soChoConLai` | Có | |
| Registration | | Có |
| User / Student | | Có |
| auth_db | | Có |
| registration_db | | Có |

### Quy tắc thay đổi số chỗ

| Thao tác | Được thực hiện ở đâu |
| :--- | :--- |
| Tạo Course | course-service |
| Sửa thông tin Course | course-service |
| Xoá Course | course-service |
| Khởi tạo `soChoConLai` | course-service |
| Trừ `soChoConLai` | course-service → reserve-seat |
| Hoàn `soChoConLai` | course-service → release-seat |
| registration-service tự sửa `soChoConLai` | KHÔNG được phép |

<br>

## 7. Biên giới của registration-service

| Thành phần | Thuộc registration-service |
| :--- | :--- |
| Registration | Có |
| studentId | Có |
| courseId | Có |
| trangThai | Có |
| ngayDangKy | Có |
| course_db | Không |
| Course Entity | Không |
| `soChoConLai` | Không |

### Quy tắc

- registration-service chỉ lưu `courseId`, không tạo bảng Course.
- registration-service không truy cập trực tiếp `course_db`.
- Muốn giữ chỗ phải gọi `reserve-seat`.
- Muốn hoàn chỗ phải gọi `release-seat`.
- Registration chỉ được lưu sau khi course-service xác nhận reserve-seat thành công.

<br>

## 8. Biên giới của auth-service

| Chức năng | auth-service |
| :--- | :--- |
| Quản lý User | Có |
| Quản lý Student | Có |
| Đăng nhập | Có |
| Kiểm tra username/password | Có |
| Sinh JWT | Có |
| Xác định role ADMIN/STUDENT | Có |
| Quản lý Course | Không |
| Quản lý Registration | Không |
| Truy cập course_db | Không |
| Truy cập registration_db | Không |

<br>

## 9. Biên giới của api-gateway

| Gateway được làm | Gateway không làm |
| :--- | :--- |
| Định tuyến Request | Quản lý Course |
| RewritePath | Quản lý Registration |
| Kiểm tra sự tồn tại của Authorization Header | Truy cập Database nghiệp vụ |
| Kiểm tra API Key | Thay đổi `soChoConLai` |
| CORS | Tạo Registration |
| Chuyển Request tới Service | Chứa Business Logic của Course |
| Expose API công khai | Expose `/internal/**` |

### Security Boundary

| Route | Cơ chế |
| :--- | :--- |
| /api/auth/login | Public |
| GET /api/courses/** | Public |
| POST/PUT/DELETE /api/courses/** | JWT + ADMIN |
| /api/registrations/** | JWT |
| /api/public/courses | X-API-KEY |
| /internal/courses/** | Không expose qua Gateway |

<br>

## 10. Biên giới Frontend

Frontend là thành phần giao diện, KHÔNG phải service backend và không được gọi trực tiếp các service phía sau.

| Frontend được phép | Frontend không được phép |
| :--- | :--- |
| http://localhost:8080/api/auth/** | http://localhost:8081/** |
| http://localhost:8080/api/courses/** | http://localhost:8082/** |
| http://localhost:8080/api/registrations/** | http://localhost:8083/** |
| http://localhost:8080/api/public/courses | /internal/** |

### Axios Boundary

| Thành phần | Quy tắc |
| :--- | :--- |
| axiosClient.ts | Axios instance dùng chung |
| VITE_API_BASE_URL | Trỏ tới API Gateway |
| courseApi.ts | Gọi qua axiosClient |
| authApi.ts | Gọi qua axiosClient |
| registrationApi.ts | Gọi qua axiosClient |
| Hardcode localhost:8081 | Không |
| Hardcode localhost:8082 | Không |
| Hardcode localhost:8083 | Không |

<br>

## 11. Sơ đồ biên giới Service

```text
                         crs-frontend
                            :5173
                              |
                              | HTTP /api/**
                              v
                     +-------------------+
                     |    api-gateway    |
                     |       :8080       |
                     | Routing / JWT     |
                     | API Key / CORS    |
                     +---------+---------+
                               |
              +----------------+----------------+
              |                |                |
              v                v                v
       auth-service     course-service   registration-service
          :8081             :8082              :8083
            |                  |                  |
            v                  v                  v
         auth_db           course_db       registration_db
                               ^
                               |
                               | REST API nội bộ
                               |
                     registration-service