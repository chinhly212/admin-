# ConTra Admin

Trang quản trị cấp **PRO vĩnh viễn** cho tài khoản ConTra. Giao diện tĩnh chạy trên GitHub Pages và dùng Supabase Auth + Postgres RLS.

## Supabase project

- Project ref: `sfibzrpvfbvscbghbnjv`
- URL: `https://sfibzrpvfbvscbghbnjv.supabase.co`
- Frontend key: publishable key (được phép công khai trong trình duyệt).
- Tuyệt đối không đưa `service_role` hoặc secret key vào repository hay APK.

## Khởi tạo Admin đầu tiên

1. Mở Supabase Dashboard của project `contra-pro-admin`.
2. Vào Authentication → Users → Add user, tạo tài khoản email/mật khẩu quản trị.
3. Mở SQL Editor và chạy (thay email bằng email vừa tạo):

```sql
update auth.users
set raw_app_meta_data = coalesce(raw_app_meta_data, '{}'::jsonb)
  || jsonb_build_object('role', 'admin')
where email = 'admin@example.com';
```

4. Đăng xuất/đăng nhập lại để nhận JWT mới có `app_metadata.role = admin`.
5. Mở trang Admin, đăng nhập bằng tài khoản đó.

## Chức năng

- Tìm chính xác theo mã định danh tài khoản.
- Kiểm tra FREE / PRO.
- Cấp PRO vĩnh viễn bằng thao tác upsert.
- Không có chức năng thu hồi hoặc ngày hết hạn.
- RLS chỉ cho Admin được ghi dữ liệu; public chỉ đọc trạng thái entitlement để ứng dụng có thể kiểm tra.

## Triển khai GitHub Pages

Workflow đã được thêm tại `.github/workflows/pages.yml`. Lần chạy đầu tiên báo lỗi ở bước **Configure Pages** vì GitHub Pages chưa được bật cho repository.

Cần bật một lần:
1. Mở [Settings → Pages của admin-](https://github.com/chinhly212/admin-/settings/pages).
2. Trong **Build and deployment**, chọn **Source: GitHub Actions**.
3. Chạy lại workflow trong tab **Actions** (Deploy ConTra Admin to GitHub Pages).

Sau khi deploy thành công, trang sẽ ở: https://chinhly212.github.io/admin-/

## Lưu ý tích hợp Android

Repository Contra hiện đang là bản phục hồi/decompile, chưa phải dự án Android Gradle build được. Trang quản trị và bảng entitlement đã được tạo riêng; chưa thay đổi APK. Để bật PRO trong app, cần khôi phục project Gradle, xác định chính xác luồng tạo/đọc account ID hiện tại rồi tích hợp truy vấn `contra_entitlements` chỉ đọc theo `account_id`. Không được giả định ID hoặc thay luồng đăng nhập hiện tại.
