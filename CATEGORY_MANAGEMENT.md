## 📂 Quản Lý Danh Mục (Category Management)

### ✨ Các Chức Năng

Ứng dụng hỗ trợ đầy đủ các chức năng quản lý danh mục:

1. **📋 Xem Danh Sách** - Hiển thị tất cả danh mục
2. **➕ Thêm Danh Mục** - Tạo danh mục mới
3. **✏️ Sửa Danh Mục** - Cập nhật thông tin danh mục
4. **🗑️ Xóa Danh Mục** - Xóa danh mục

### 📂 Cấu Trúc Thư Mục

```
src/main/
├── java/com/example/DACKJ2EE/
│   ├── Model/
│   │   └── Category.java (Entity với getters/setters)
│   ├── Repository/
│   │   └── CategoryRepository.java (JPA Repository)
│   ├── Service/
│   │   └── CategoryService.java (Business Logic)
│   └── Controller/
│       └── CategoryController.java (API Endpoints)
└── resources/
    └── templates/categories/
        ├── list.html (Danh sách danh mục)
        └── form.html (Form thêm/sửa danh mục)
```

### 🔗 Các Endpoint

| Phương Thức | URL | Mô Tả |
|------------|-----|-------|
| GET | `/categories` | Xem danh sách danh mục |
| GET | `/categories/add` | Form thêm danh mục |
| POST | `/categories/save` | Lưu danh mục mới |
| GET | `/categories/edit/{id}` | Form sửa danh mục |
| POST | `/categories/update/{id}` | Cập nhật danh mục |
| GET | `/categories/delete/{id}` | Xóa danh mục |

### 🗄️ Database

Sử dụng MySQL với bảng `category`:

```sql
CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);
```

### 🚀 Cách Chạy

```bash
# Build project
./mvnw clean build

# Chạy ứng dụng
./mvnw spring-boot:run
```

Truy cập: `http://localhost:8080/categories`

### 💾 Lưu Ý

- Danh mục được lưu trữ trong cơ sở dữ liệu MySQL
- Mỗi danh mục có ID duy nhất (tự động tăng)
- Tên danh mục là trường bắt buộc
- Xóa danh mục sẽ yêu cầu xác nhận từ người dùng

