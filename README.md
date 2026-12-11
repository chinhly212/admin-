# ConTra Admin

Trang quản trị ConTra chạy trên GitHub Pages, sử dụng Supabase Auth + Postgres RLS.

## Supabase

- Project ref: `sfibzrpvfbvscbghbnjv`
- URL: `https://sfibzrpvfbvscbghbnjv.supabase.co`
- Frontend chỉ dùng publishable key.
- Không đưa `service_role` hoặc secret key vào repository hay APK.

## Khởi tạo Admin

1. Trong Supabase Dashboard → Authentication → Users, tạo tài khoản quản trị.
2. Chạy SQL (thay email bằng email Admin):

```sql
update auth.users
set raw_app_meta_data = coalesce(raw_app_meta_data, '{}'::jsonb)
  || jsonb_build_object('role', 'admin')
where email = 'admin@example.com';
```

3. Đăng xuất rồi đăng nhập lại để JWT nhận `app_metadata.role = admin`.
4. Mở trang Admin và đăng nhập.

## Chức năng hiện có trên trang web

- Tra cứu tài khoản theo mã định danh.
- Xem trạng thái FREE / PRO và cấp PRO vĩnh viễn.
- Tạo mã khuyến mãi bằng mã tự nhập hoặc mã ngẫu nhiên.
- Mã có thể cấp một/nhiều feature key hoặc cấp quyền theo gói.
- Cấu hình số ngày hiệu lực, giá trị tham chiếu VNĐ, tổng lượt đổi, lượt mỗi tài khoản và hạn dùng mã.
- Liệt kê mã đã tạo, sao chép mã và bật/tắt mã.
- RLS chỉ cho tài khoản có `app_metadata.role = admin` quản lý mã; danh mục tính năng đang bật có thể được đọc công khai.

## Hiển thị quyền lợi gói trong Admin

Trong biểu mẫu tạo mã theo gói, Admin tải danh mục gói và bảng `contra_plan_features` trực tiếp từ Supabase. Phần mô tả ngay dưới ô chọn gói hiển thị tên gói, giá, thời hạn và các tính năng đang được gán thực tế; nếu gói chưa có feature mapping, giao diện báo rõ **Chưa gán tính năng** thay vì tự quảng cáo quyền lợi chưa cấu hình.

## Danh mục feature key ban đầu

Các key đã tạo để chuẩn bị đối chiếu với app: `screen_ocr`, `screen_translate`, `translation_engines`, `subtitle_processing`, `tts_vieneu`, `voice_model_download`, `voice_cloning`.

**Chưa gán các key này vào gói 15k/50k/130k.** Cần hoàn tất đối chiếu điểm gọi tính năng trong app trước khi bật khóa/mở thật. Gói 130k/90 ngày được xác nhận là toàn bộ PRO; mapping 15k và 50k vẫn cần chốt.

## Trạng thái backend và tích hợp app

Đã tạo các bảng `contra_feature_catalog`, `contra_plan_features`, `contra_account_feature_grants`, `contra_promo_codes`, `contra_promo_redemptions`; RLS bật. RPC `apply_contra_promo_code` xử lý kiểm tra mã, giới hạn lượt và cấp quyền trong transaction, chỉ `service_role` được gọi.

Chưa mở endpoint đổi mã cho ứng dụng: APK hiện lưu member ID theo luồng license cũ và chưa có danh tính backend được xác thực ở Supabase. Không được cho app tự gửi một account ID tùy ý rồi cấp quyền, vì người khác có thể giả mạo ID. Cần tích hợp xác minh danh tính/thiết bị hiện tại trước khi công khai API đổi mã.

Repository Contra hiện là bản phục hồi/decompile, chưa có Android Gradle project hoàn chỉnh. Admin web đã được cập nhật; **APK ConTra chưa được thay đổi** và chưa có màn hình chọn gói/nhập mã trong app.

## GitHub Pages

Trang: https://chinhly212.github.io/admin/

Workflow: https://github.com/chinhly212/admin-/actions/workflows/pages.yml

## Android Admin APK

Native Android app source ở `app/` (package `com.chinhly.contraadmin`). Workflow build: https://github.com/chinhly212/admin-/actions/workflows/android-apk.yml.


## Chính sách quyền hiện hành (2026-12-11)

- Chỉ Text To Speech là tính năng PRO. Các chức năng còn lại của ConTra là FREE.
- Nhóm quyền PRO gồm VieNeu TTS (`tts_vieneu`), tạo giọng từ mẫu (`voice_cloning`) và tải/quản lý model giọng (`voice_model_download`).
- PRO 7 ngày, 30 ngày, 90 ngày và PRO vĩnh viễn có cùng quyền lợi TTS; chỉ thời hạn khác nhau.
- Trang Admin hiển thị quyền lợi gói trực tiếp từ `contra_plan_features`; không tự suy diễn quyền lợi từ tên gói.
- Thao tác cấp PRO vĩnh viễn trong Admin chỉ cấp entitlement PRO, và bộ quyền hiệu lực được backend giới hạn theo mapping PRO hiện hành (Text To Speech).


## Chính sách quyền PRO mới nhất

- Chỉ Text To Speech là PRO; trình biên tập video, dịch màn hình/OCR/phụ đề, tải video và mọi chức năng khác là FREE.
- Admin chỉ được tạo mã cấp trực tiếp các quyền TTS: `tts_vieneu`, `voice_cloning`, `voice_model_download`.
- Edge Function `contra-admin-promo` kiểm tra allowlist TTS phía máy chủ; không chỉ dựa vào bộ lọc giao diện.
- Các gói PRO 7/30/90 ngày và PRO vĩnh viễn có cùng quyền lợi TTS; chỉ thời hạn khác nhau.
- Quy tắc này thay thế mọi mô tả cũ về việc Admin có thể cấp mã mở tùy ý các feature key.
