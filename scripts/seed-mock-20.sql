-- =============================================================================
-- TripMind Mock Data Seed (20 objects per table, 100% compatible with 18-table
-- VARCHAR(20) prefixed ID schema in backend/src/main/resources/db/schema.sql)
-- Common demo password hash for all seeded users (BCrypt for "Password123!"):
--   $2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q
-- =============================================================================

BEGIN;

-- Clear transactional/mock rows safely while preserving schema
TRUNCATE TABLE
    blog_upvotes,
    blog_comments,
    blog_posts,
    destination_knowledge,
    ai_proposals,
    ai_tool_executions,
    messages,
    conversations,
    trip_checklist_items,
    expenses,
    activity_alternatives,
    activities,
    itinerary_days,
    user_places,
    trips,
    places,
    users
RESTART IDENTITY CASCADE;

-- Ensure 20 destinations (DEST0000001..DEST0000015 come from schema.sql + 5 more below)
INSERT INTO destinations (id, provider, name, country, latitude, longitude, timezone, metadata)
VALUES
    ('DEST0000016', 'MANUAL', 'Tam Đảo', 'Việt Nam', 21.455500, 105.644200, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Thị trấn nghỉ dưỡng trên núi mát mẻ quanh năm gần Hà Nội."}'),
    ('DEST0000017', 'MANUAL', 'Côn Đảo', 'Việt Nam', 8.685200, 106.607900, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Quần đảo hoang sơ với bãi biển trong xanh và di tích lịch sử."}'),
    ('DEST0000018', 'MANUAL', 'Cát Bà', 'Việt Nam', 20.727300, 107.048100, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Đảo ngọc vịnh Lan Hạ nổi tiếng với vườn quốc gia và chèo kayak."}'),
    ('DEST0000019', 'MANUAL', 'Mộc Châu', 'Việt Nam', 20.844200, 104.640100, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Cao nguyên xanh với đồi chè trái tim, thác Dải Yếm và mùa hoa mận."}'),
    ('DEST0000020', 'MANUAL', 'Hà Giang', 'Việt Nam', 22.823300, 104.983600, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Cao nguyên đá Đồng Văn hùng vĩ với đèo Mã Pí Lèng và sông Nho Quế."}')
ON CONFLICT (id) DO NOTHING;

-- 1. 20 Users (USER0000001..USER0000020 - avatar_url lưu đường dẫn MinIO)
INSERT INTO users (id, email, password_hash, name, avatar_url, role, is_active, token_version, travel_style, budget_preference, preferences_json)
VALUES
    ('USER0000001', 'hao270904@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Trần Song Hào', 'users/USER0000001/avatar.jpg', 'ADMIN', true, 0, 'BALANCED', 'MODERATE', '["ẩm thực", "khám phá", "chụp ảnh"]'),
    ('USER0000002', 'nguyen.anh.tuan@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Nguyễn Anh Tuấn', 'users/USER0000002/avatar.jpg', 'USER', true, 0, 'FAST_PACED', 'BUDGET', '["phượt", "thiên nhiên", "cà phê"]'),
    ('USER0000003', 'le.thu.thao@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Lê Thu Thảo', 'users/USER0000003/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["biển", "ẩm thực", "nghỉ dưỡng"]'),
    ('USER0000004', 'pham.minh.duc@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Phạm Minh Đức', 'users/USER0000004/avatar.jpg', 'USER', true, 0, 'RELAXED', 'LUXURY', '["resort", "spa", "hải sản"]'),
    ('USER0000005', 'hoang.mai.linh@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Hoàng Mai Linh', 'users/USER0000005/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["văn hóa", "bảo tàng", "ẩm thực đường phố"]'),
    ('USER0000006', 'tran.quoc.huy@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Trần Quốc Huy', 'users/USER0000006/avatar.jpg', 'USER', true, 0, 'FAST_PACED', 'MODERATE', '["leo núi", "cắm trại"]'),
    ('USER0000007', 'do.hai.yen@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Đỗ Hải Yến', 'users/USER0000007/avatar.jpg', 'USER', true, 0, 'RELAXED', 'MODERATE', '["check-in", "cà phê", "biển"]'),
    ('USER0000008', 'vu.dinh.khoi@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Vũ Đình Khôi', 'users/USER0000008/avatar.jpg', 'USER', true, 0, 'BALANCED', 'BUDGET', '["di sản", "chợ đêm"]'),
    ('USER0000009', 'bui.thanh.hang@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Bùi Thanh Hằng', 'users/USER0000009/avatar.jpg', 'USER', true, 0, 'RELAXED', 'LUXURY', '["du thuyền", "ẩm thực"]'),
    ('USER0000010', 'dang.tien.dung@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Đặng Tiến Dũng', 'users/USER0000010/avatar.jpg', 'USER', true, 0, 'FAST_PACED', 'BUDGET', '["thám hiểm", "đảo"]'),
    ('USER0000011', 'ngo.minh.ngoc@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Ngô Minh Ngọc', 'users/USER0000011/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["gia đình", "công viên"]'),
    ('USER0000012', 'ly.gia.bao@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Lý Gia Bảo', 'users/USER0000012/avatar.jpg', 'USER', true, 0, 'FAST_PACED', 'MODERATE', '["thể thao nước", "lặn biển"]'),
    ('USER0000013', 'duong.thu.trang@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Dương Thu Trang', 'users/USER0000013/avatar.jpg', 'USER', true, 0, 'RELAXED', 'MODERATE', '["hoa", "homestay"]'),
    ('USER0000014', 'phan.van.khanh@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Phan Văn Khánh', 'users/USER0000014/avatar.jpg', 'USER', true, 0, 'BALANCED', 'BUDGET', '["xe máy", "đèo núi"]'),
    ('USER0000015', 'vo.ngoc.diem@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Võ Ngọc Diễm', 'users/USER0000015/avatar.jpg', 'USER', true, 0, 'RELAXED', 'LUXURY', '["nghỉ dưỡng", "cảnh đẹp"]'),
    ('USER0000016', 'truong.quang.vinh@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Trương Quang Vinh', 'users/USER0000016/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["lịch sử", "kiến trúc"]'),
    ('USER0000017', 'dinh.phuong.anh@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Đinh Phương Anh', 'users/USER0000017/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["ẩm thực", "mua sắm"]'),
    ('USER0000018', 'huynh.tan.tai@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Huỳnh Tấn Tài', 'users/USER0000018/avatar.jpg', 'USER', true, 0, 'FAST_PACED', 'BUDGET', '["miền tây", "chợ nổi"]'),
    ('USER0000019', 'mai.hoang.yen@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Mai Hoàng Yến', 'users/USER0000019/avatar.jpg', 'USER', true, 0, 'RELAXED', 'MODERATE', '["săn mây", "trà chiều"]'),
    ('USER0000020', 'luong.duc.thinh@gmail.com', '$2a$10$db/NC54h.0QKMMhj/v2oyO7xWCUW8FTy.v1HRbVNBX0BF4Ynhvi4q', 'Lương Đức Thịnh', 'users/USER0000020/avatar.jpg', 'USER', true, 0, 'BALANCED', 'MODERATE', '["nhiếp ảnh", "phố cổ"]');

-- 2. 20 Places (PLACE0000001..PLACE0000020 - photo_urls lưu mảng MinIO paths)
INSERT INTO places (id, provider, external_id, name, category, latitude, longitude, rating, user_ratings_total, price_level, address, photo_urls, adopted_via)
VALUES
    ('PLACE0000001', 'GOOGLE', 'ChIJCy6-0AfnNDERksvN3kgSAig', 'Nhà thờ Tam Đảo', 'church', 21.455835, 105.643449, 4.5, 3200, 0, 'Km21 dốc Tam Đảo, Tam Đảo, Phú Thọ 280000, Việt Nam', '["places/PLACE0000001/photo-1.jpg", "places/PLACE0000001/photo-2.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000002', 'GOOGLE', 'ChIJeT3nBk_lNDEReVScOm2Nqng', 'Nhà Hàng Thông Đỏ Tam Đảo', 'vietnamese_restaurant', 21.455401, 105.645643, 4.9, 640, 2, '79 đường Tây Thiên, tổ dân phố số 1, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000002/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000003', 'GOOGLE', 'ChIJt9QeqsLnNDERe6yYy9YBfnc', 'Cổng Trời Tam Đảo', 'tourist_attraction', 21.456739, 105.640515, 4.4, 1850, 0, 'Tam Dương Bắc, Phú Thọ, Việt Nam', '["places/PLACE0000003/photo-1.jpg", "places/PLACE0000003/photo-2.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000004', 'GOOGLE', 'ChIJpZZsbADnNDERwoejRckZX4c', 'La May Coffee & Tea Tam Đảo', 'coffee_shop', 21.453279, 105.635236, 4.9, 410, 2, '22 Đ. Trần Quốc Tuấn, Tam Dương Bắc, Phú Thọ, Việt Nam', '["places/PLACE0000004/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000005', 'GOOGLE', 'ChIJ6ZRcPQDnNDERIqnWrc9vpdg', 'Thị trấn Tam Đảo Mờ sương', 'tourist_attraction', 21.454851, 105.643965, 4.4, 920, 0, 'FJ3V+WHW, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000005/photo-1.jpg"]'::jsonb, 'SAVED'),
    ('PLACE0000006', 'GOOGLE', 'ChIJIwuzvqDlNDERghqzZqCqefU', 'Nhà Hàng Dân Tộc Quán Tam Đảo', 'vietnamese_restaurant', 21.414358, 105.621268, 4.8, 530, 2, 'Km13 QL2B, Tam Đảo, Vĩnh Phúc 15000, Việt Nam', '["places/PLACE0000006/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000007', 'GOOGLE', 'ChIJ8QyghInCNDER5RRaSnD8mkY', 'Vườn quốc gia Tam Đảo', 'national_park', 21.418594, 105.623517, 4.5, 1420, 1, 'Km 13, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000007/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000008', 'GOOGLE', 'ChIJq67PXADnNDERZfnvfdRz4L4', 'Nhà Hàng Dương Xỉ', 'asian_restaurant', 21.457139, 105.645665, 4.9, 380, 2, 'FJ4W+V6G, Tam Đảo, Vĩnh Phúc, Việt Nam', '["places/PLACE0000008/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000009', 'GOOGLE', 'ChIJ9W1-7vnnNDERD0bPlB8nhAk', 'Cầu Mây Tam Đảo', 'tourist_attraction', 21.451565, 105.636901, 4.4, 2100, 1, 'QL2B, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000009/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000010', 'GOOGLE', 'ChIJ21KdDADnNDERigjPnZejG6g', 'MAY ROOFTOP & BBQ - Tiệm nướng TAM ĐẢO', 'restaurant', 21.453904, 105.644910, 4.7, 490, 2, '30 Võ Nguyên Giáp, tổ dân phố 1, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000010/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000011', 'GOOGLE', 'ChIJU-oUn8DnNDERuHYY7j1Qg2w', 'Nhà Hàng Thiên Hương Tam Đảo', 'restaurant', 21.455515, 105.645801, 4.7, 310, 2, 'Tổ dân phố 1, Tam Đảo, Phú Thọ, Việt Nam', '["places/PLACE0000011/photo-1.jpg"]'::jsonb, 'SAVED'),
    ('PLACE0000012', 'GOOGLE', 'ChIJXZ2cGO9ncDERm5wUjlVIb6c', 'Vinpearl Beachfront Nha Trang', 'resort_hotel', 12.233433, 109.197112, 4.9, 5400, 3, '78-80 Trần Phú, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000012/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000013', 'GOOGLE', 'ChIJUfK4YYxncDERfB2v8ZdvXxE', 'Tháp Bà Ponagar', 'tourist_attraction', 12.265366, 109.195368, 4.5, 9800, 1, '61 Hai Tháng Tư, Bắc Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000013/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000014', 'GOOGLE', 'ChIJl255An1ncDER0HWBSEqA9CA', 'Ngoc Trai Seafood Restaurant - Since 2004', 'seafood_restaurant', 12.237458, 109.189907, 4.8, 1650, 2, '97 Nguyễn Thị Minh Khai, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000014/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000015', 'GOOGLE', 'ChIJ6VnfP3ldcDERHoQBNdIRQhs', 'Chùa Long Sơn', 'buddhist_temple', 12.250180, 109.180175, 4.3, 4100, 0, '22 Đ. 23 Tháng 10, Tây Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000015/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000016', 'GOOGLE', 'ChIJBQeZkHtncDERDHPjUfZwEys', 'Alpaca', 'restaurant', 12.241105, 109.193239, 4.8, 870, 2, '10/1B Nguyễn Thiện Thuật, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000016/photo-1.jpg"]'::jsonb, 'ITINERARY'),
    ('PLACE0000017', 'GOOGLE', 'ChIJ2TBhifdncDER-bv_z5RkrGo', 'Chợ Đêm Nha Trang', 'market', 12.239717, 109.196442, 3.8, 3200, 1, 'Trần Phú, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000017/photo-1.jpg"]'::jsonb, 'SAVED'),
    ('PLACE0000018', 'GOOGLE', 'ChIJS-TJqbhjcDERzuMnle9w9MY', 'Khu bảo tồn biển Hòn Mun', 'nature_preserve', 12.169998, 109.300205, 4.4, 2400, 2, '735 Nguyễn Tất Thành, Nha Trang, Khánh Hòa, Việt Nam', '["places/PLACE0000018/photo-1.jpg"]'::jsonb, 'AI_GENERATE'),
    ('PLACE0000019', 'GOOGLE', 'ChIJA-9FNQBncDERyloKoP5HMIo', 'Nhà Hàng Cá Bay - View Biển', 'restaurant', 12.253634, 109.196299, 4.8, 720, 2, '02 Lê Lợi, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000019/photo-1.jpg"]'::jsonb, 'PROPOSAL'),
    ('PLACE0000020', 'GOOGLE', 'ChIJ____YjZncDERGNP0e4TWvWw', 'Bảo Tàng Hải Dương Học', 'museum', 12.207329, 109.214655, 4.2, 4700, 1, '1 Cầu Đá - Hòn Một, Nha Trang, Khánh Hòa 650000, Việt Nam', '["places/PLACE0000020/photo-1.jpg"]'::jsonb, 'ITINERARY');

-- 3. 20 Trips (TRIP0000001..TRIP0000020)
INSERT INTO trips (id, user_id, destination_id, name, start_date, end_date, travelers, budget, currency, travel_style, budget_preference, preferences_json, group_profile)
VALUES
    ('TRIP0000001', 'USER0000001', 'DEST0000016', 'Kế hoạch du lịch Tam Đảo 2 ngày 1 đêm', '2026-11-23', '2026-11-24', 2, 2000000, 'VND', 'BALANCED', 'MODERATE', '["săn mây", "ẩm thực"]', '{"children": 0, "note": "Cặp đôi đi cuối tuần"}'),
    ('TRIP0000002', 'USER0000001', 'DEST0000016', 'Khám phá Tam Đảo cuối tuần', '2026-11-26', '2026-11-27', 2, 2500000, 'VND', 'RELAXED', 'MODERATE', '["cà phê", "nhà thờ đá"]', '{}'),
    ('TRIP0000003', 'USER0000003', 'DEST0000010', 'Kế hoạch du lịch Nha Trang 7 ngày 6 đêm', '2026-11-26', '2026-12-02', 4, 5000000, 'VND', 'BALANCED', 'MODERATE', '["biển", "hải sản"]', '{}'),
    ('TRIP0000004', 'USER0000002', 'DEST0000001', 'Đà Nẵng - Bà Nà - Sơn Trà 4 ngày', '2026-12-05', '2026-12-08', 2, 6500000, 'VND', 'FAST_PACED', 'MODERATE', '["biển Mỹ Khê", "cầu Rồng"]', '{}'),
    ('TRIP0000005', 'USER0000004', 'DEST0000002', 'Phố cổ Hội An & Cù Lao Chàm 3 ngày', '2026-12-10', '2026-12-12', 2, 7000000, 'VND', 'RELAXED', 'LUXURY', '["đèn lồng", "ẩm thực"]', '{}'),
    ('TRIP0000006', 'USER0000005', 'DEST0000003', 'Hành trình di sản Cố đô Huế', '2026-12-14', '2026-12-16', 3, 4800000, 'VND', 'BALANCED', 'BUDGET', '["Đại Nội", "nhã nhạc"]', '{"seniors": 1, "note": "Nhịp đi nhẹ nhàng"}'),
    ('TRIP0000007', 'USER0000006', 'DEST0000004', 'Food tour Phố cổ Hà Nội cuối tuần', '2026-12-18', '2026-12-20', 2, 3200000, 'VND', 'FAST_PACED', 'BUDGET', '["phở", "bún chả", "Hồ Gươm"]', '{}'),
    ('TRIP0000008', 'USER0000007', 'DEST0000005', 'Du thuyền Vịnh Hạ Long 2 ngày 1 đêm', '2026-12-22', '2026-12-23', 2, 8500000, 'VND', 'RELAXED', 'LUXURY', '["du thuyền", "chèo kayak"]', '{"motionSickness": true}'),
    ('TRIP0000009', 'USER0000008', 'DEST0000006', 'Săn mây Fansipan & Bản Cát Cát', '2026-12-26', '2026-12-29', 4, 9200000, 'VND', 'BALANCED', 'MODERATE', '["ruộng bậc thang", "Fansipan"]', '{}'),
    ('TRIP0000010', 'USER0000009', 'DEST0000007', 'Tràng An - Hang Múa - Bái Đính 2 ngày', '2027-01-02', '2027-01-03', 3, 3500000, 'VND', 'BALANCED', 'MODERATE', '["hang động", "chụp ảnh"]', '{}'),
    ('TRIP0000011', 'USER0000010', 'DEST0000008', 'Khám phá Sài Gòn & địa đạo Củ Chi', '2027-01-05', '2027-01-07', 2, 4500000, 'VND', 'FAST_PACED', 'MODERATE', '["cà phê", "chợ Bến Thành"]', '{}'),
    ('TRIP0000012', 'USER0000011', 'DEST0000009', 'Đà Lạt ngàn hoa & săn mây Cầu Đất', '2027-01-10', '2027-01-13', 4, 7800000, 'VND', 'RELAXED', 'MODERATE', '["đồi thông", "lẩu gà lá é"]', '{"children": 1, "childAges": [6]}'),
    ('TRIP0000013', 'USER0000012', 'DEST0000011', 'Nghỉ dưỡng Đảo Ngọc Phú Quốc 4 ngày', '2027-01-15', '2027-01-18', 2, 12000000, 'VND', 'RELAXED', 'LUXURY', '["hoàng hôn", "lặn ngắm san hô"]', '{}'),
    ('TRIP0000014', 'USER0000013', 'DEST0000012', 'Quy Nhơn - Kỳ Co - Eo Gió 3 ngày', '2027-01-20', '2027-01-22', 3, 5600000, 'VND', 'BALANCED', 'MODERATE', '["biển xanh", "bánh xèo tôm nhảy"]', '{}'),
    ('TRIP0000015', 'USER0000014', 'DEST0000013', 'Chợ nổi Cái Răng & miệt vườn Cần Thơ', '2027-01-24', '2027-01-25', 2, 2800000, 'VND', 'BALANCED', 'BUDGET', '["chợ nổi", "trái cây"]', '{}'),
    ('TRIP0000016', 'USER0000015', 'DEST0000014', 'Cuối tuần thư giãn tại Vũng Tàu', '2027-02-01', '2027-02-02', 4, 4200000, 'VND', 'RELAXED', 'MODERATE', '["tượng Chúa", "bánh khọt"]', '{}'),
    ('TRIP0000017', 'USER0000016', 'DEST0000015', 'Mũi Né - Đồi Cát Bay - Bàu Trắng', '2027-02-05', '2027-02-07', 2, 4900000, 'VND', 'BALANCED', 'MODERATE', '["xe jeep", "làng chài"]', '{}'),
    ('TRIP0000018', 'USER0000017', 'DEST0000017', 'Côn Đảo tâm linh & biển Đầm Trầu', '2027-02-10', '2027-02-12', 2, 9500000, 'VND', 'RELAXED', 'MODERATE', '["bãi biển hoang sơ", "di tích"]', '{}'),
    ('TRIP0000019', 'USER0000018', 'DEST0000018', 'Cát Bà & chèo kayak Vịnh Lan Hạ', '2027-02-14', '2027-02-16', 5, 8000000, 'VND', 'FAST_PACED', 'BUDGET', '["kayak", "vườn quốc gia"]', '{}'),
    ('TRIP0000020', 'USER0000019', 'DEST0000020', 'Phượt cung đường Hạnh Phúc Hà Giang', '2027-02-20', '2027-02-23', 4, 7200000, 'VND', 'FAST_PACED', 'BUDGET', '["Mã Pí Lèng", "Nho Quế"]', '{}');

-- 4. 20 User Places (UPLC0000001..UPLC0000020)
INSERT INTO user_places (id, user_id, place_id, trip_id, is_saved, verdict, note, saved_at)
VALUES
    ('UPLC0000001', 'USER0000001', 'PLACE0000001', 'TRIP0000001', true, 'LIKE', 'Kiến trúc đá rất đẹp vào buổi sáng sớm', NOW()),
    ('UPLC0000002', 'USER0000001', 'PLACE0000002', 'TRIP0000001', true, 'LIKE', 'Đồ ăn ngon, không gian ấm cúng', NOW()),
    ('UPLC0000003', 'USER0000001', 'PLACE0000004', 'TRIP0000002', true, 'LIKE', 'View thung lũng săn mây cực đỉnh', NOW()),
    ('UPLC0000004', 'USER0000002', 'PLACE0000003', 'TRIP0000001', true, 'LIKE', 'Gió mát, nhìn toàn cảnh thị trấn', NOW()),
    ('UPLC0000005', 'USER0000002', 'PLACE0000007', NULL, true, 'LIKE', 'Đường trekking xuyên rừng rất thú vị', NOW()),
    ('UPLC0000006', 'USER0000003', 'PLACE0000012', 'TRIP0000003', true, 'LIKE', 'Sát biển Trần Phú, tiện di chuyển', NOW()),
    ('UPLC0000007', 'USER0000003', 'PLACE0000013', 'TRIP0000003', true, 'LIKE', 'Di tích Chăm Pa cổ kính nổi tiếng', NOW()),
    ('UPLC0000008', 'USER0000003', 'PLACE0000014', 'TRIP0000003', true, 'LIKE', 'Hải sản tươi sống, giá hợp lý', NOW()),
    ('UPLC0000009', 'USER0000003', 'PLACE0000017', 'TRIP0000003', false, 'DISLIKE', 'Đông đúc và giá đồ lưu niệm hơi cao', NOW()),
    ('UPLC0000010', 'USER0000004', 'PLACE0000018', 'TRIP0000003', true, 'LIKE', 'Nước biển trong vắt, lặn san hô rất đẹp', NOW()),
    ('UPLC0000011', 'USER0000005', 'PLACE0000015', NULL, true, 'LIKE', 'Tượng Phật trắng uy nghiêm trên đồi', NOW()),
    ('UPLC0000012', 'USER0000006', 'PLACE0000009', NULL, true, 'LIKE', 'Nhiều góc chụp ảnh giữa sương mù', NOW()),
    ('UPLC0000013', 'USER0000007', 'PLACE0000010', NULL, true, 'LIKE', 'Đồ nướng ngon hợp thời tiết se lạnh', NOW()),
    ('UPLC0000014', 'USER0000008', 'PLACE0000016', NULL, true, 'LIKE', 'Phong cách quán ấm cúng ở trung tâm', NOW()),
    ('UPLC0000015', 'USER0000009', 'PLACE0000019', NULL, true, 'LIKE', 'Ngắm vịnh Nha Trang rất thoáng', NOW()),
    ('UPLC0000016', 'USER0000010', 'PLACE0000020', NULL, true, 'LIKE', 'Nhiều mẫu sinh vật biển phong phú', NOW()),
    ('UPLC0000017', 'USER0000011', 'PLACE0000005', NULL, true, 'LIKE', 'Không khí trong lành đặc trưng', NOW()),
    ('UPLC0000018', 'USER0000012', 'PLACE0000006', NULL, true, 'LIKE', 'Lẩu gà đồi và ngọn su su xào rất ngon', NOW()),
    ('UPLC0000019', 'USER0000013', 'PLACE0000008', NULL, true, 'LIKE', 'Phục vụ nhanh, phù hợp đi nhóm', NOW()),
    ('UPLC0000020', 'USER0000014', 'PLACE0000011', NULL, true, 'LIKE', 'Gần quảng trường, dễ tìm đường', NOW());

-- 5. 20 Itinerary Days (DAY0000001..DAY0000020)
INSERT INTO itinerary_days (id, trip_id, day_number, date, note)
VALUES
    ('DAY0000001', 'TRIP0000001', 1, '2026-11-23', 'Di chuyển từ Hà Nội lên Tam Đảo, check-in Quảng trường & Nhà thờ Đá'),
    ('DAY0000002', 'TRIP0000001', 2, '2026-11-24', 'Săn mây Cầu Mây, thưởng thức ẩm thực và trở về'),
    ('DAY0000003', 'TRIP0000002', 1, '2026-11-26', 'Khám phá Cổng Trời và thưởng thức cà phê săn mây'),
    ('DAY0000004', 'TRIP0000002', 2, '2026-11-27', 'Dạo Vườn quốc gia Tam Đảo và ăn trưa đặc sản'),
    ('DAY0000005', 'TRIP0000003', 1, '2026-11-26', 'Nhận phòng khu vực Trần Phú & dạo biển buổi chiều'),
    ('DAY0000006', 'TRIP0000003', 2, '2026-11-27', 'Tham quan Tháp Bà Ponagar, Chùa Long Sơn'),
    ('DAY0000007', 'TRIP0000003', 3, '2026-11-28', 'Tour lặn biển Hòn Mun cả ngày'),
    ('DAY0000008', 'TRIP0000003', 4, '2026-11-29', 'Khám phá Bảo tàng Hải dương học & ăn tối hải sản'),
    ('DAY0000009', 'TRIP0000004', 1, '2026-12-05', 'Tắm biển Mỹ Khê và dạo cầu Rồng Đà Nẵng'),
    ('DAY0000010', 'TRIP0000004', 2, '2026-12-06', 'Khám phá bán đảo Sơn Trà và chùa Linh Ứng'),
    ('DAY0000011', 'TRIP0000005', 1, '2026-12-10', 'Dạo phố cổ Hội An và thả đèn hoa đăng sông Hoài'),
    ('DAY0000012', 'TRIP0000006', 1, '2026-12-14', 'Tham quan Đại Nội Huế và chùa Thiên Mụ'),
    ('DAY0000013', 'TRIP0000007', 1, '2026-12-18', 'Đi bộ Hồ Gươm và thưởng thức ẩm thực Phố cổ'),
    ('DAY0000014', 'TRIP0000008', 1, '2026-12-22', 'Lên du thuyền vịnh Hạ Long và thăm hang Sửng Sốt'),
    ('DAY0000015', 'TRIP0000009', 1, '2026-12-26', 'Khám phá bản Cát Cát và dạo thị xã Sa Pa'),
    ('DAY0000016', 'TRIP0000010', 1, '2027-01-02', 'Đi thuyền Tràng An và chinh phục đỉnh Hang Múa'),
    ('DAY0000017', 'TRIP0000011', 1, '2027-01-05', 'Tham quan Dinh Độc Lập, Nhà thờ Đức Bà và phố đi bộ'),
    ('DAY0000018', 'TRIP0000012', 1, '2027-01-10', 'Dạo Hồ Xuân Hương và ăn tối lẩu gà lá é Đà Lạt'),
    ('DAY0000019', 'TRIP0000013', 1, '2027-01-15', 'Check-in Phú Quốc và ngắm hoàng hôn Bãi Trường'),
    ('DAY0000020', 'TRIP0000014', 1, '2027-01-20', 'Khám phá Eo Gió và đồi cát Phương Mai');

-- 6. 20 Activities (ACT0000001..ACT0000020)
INSERT INTO activities (id, itinerary_day_id, title, place_id, activity_type, created_by, start_time, end_time, estimated_cost, estimated_cost_source, order_index, status)
VALUES
    ('ACT0000001', 'DAY0000001', 'Tham quan Nhà thờ Đá Tam Đảo', 'PLACE0000001', 'SIGHTSEEING', 'USER', '09:00', '10:30', 0, 'USER', 0, 'DONE'),
    ('ACT0000002', 'DAY0000001', 'Ăn trưa tại Nhà Hàng Thông Đỏ', 'PLACE0000002', 'FOOD', 'USER', '11:30', '13:00', 450000, 'PRICE_LEVEL', 1, 'DONE'),
    ('ACT0000003', 'DAY0000001', 'Ngắm cảnh Cổng Trời Tam Đảo', 'PLACE0000003', 'SIGHTSEEING', 'AI', '15:00', '16:30', 0, 'AI', 2, 'DONE'),
    ('ACT0000004', 'DAY0000001', 'Thưởng thức nướng tối tại MAY BBQ', 'PLACE0000010', 'FOOD', 'AI', '18:30', '20:30', 600000, 'AI', 3, 'DONE'),
    ('ACT0000005', 'DAY0000002', 'Uống cà phê sáng La May Coffee', 'PLACE0000004', 'FOOD', 'USER', '07:30', '09:00', 140000, 'USER', 0, 'DONE'),
    ('ACT0000006', 'DAY0000002', 'Check-in Cầu Mây Tam Đảo', 'PLACE0000009', 'SIGHTSEEING', 'USER', '09:30', '11:00', 80000, 'USER', 1, 'DONE'),
    ('ACT0000007', 'DAY0000003', 'Dạo Quảng trường Thị trấn Tam Đảo', 'PLACE0000005', 'SIGHTSEEING', 'AI', '09:00', '10:30', 0, 'AI', 0, 'PLANNED'),
    ('ACT0000008', 'DAY0000003', 'Ăn trưa tại Nhà Hàng Dương Xỉ', 'PLACE0000008', 'FOOD', 'AI', '11:30', '13:00', 400000, 'AI', 1, 'PLANNED'),
    ('ACT0000009', 'DAY0000004', 'Trekking nhẹ Vườn quốc gia Tam Đảo', 'PLACE0000007', 'SIGHTSEEING', 'USER', '08:30', '11:00', 120000, 'USER', 0, 'PLANNED'),
    ('ACT0000010', 'DAY0000004', 'Dùng bữa trưa tại Dân Tộc Quán', 'PLACE0000006', 'FOOD', 'USER', '12:00', '13:30', 380000, 'PRICE_LEVEL', 1, 'PLANNED'),
    ('ACT0000011', 'DAY0000005', 'Nhận phòng Vinpearl Beachfront Nha Trang', 'PLACE0000012', 'ACCOMMODATION', 'AI', '14:00', '15:00', 1500000, 'AI', 0, 'PLANNED'),
    ('ACT0000012', 'DAY0000005', 'Dạo Chợ Đêm Nha Trang', 'PLACE0000017', 'SIGHTSEEING', 'AI', '19:00', '21:00', 250000, 'AI', 1, 'PLANNED'),
    ('ACT0000013', 'DAY0000006', 'Tham quan Tháp Bà Ponagar', 'PLACE0000013', 'SIGHTSEEING', 'AI', '08:00', '10:00', 120000, 'AI', 0, 'PLANNED'),
    ('ACT0000014', 'DAY0000006', 'Viếng Chùa Long Sơn', 'PLACE0000015', 'SIGHTSEEING', 'AI', '10:30', '12:00', 0, 'AI', 1, 'PLANNED'),
    ('ACT0000015', 'DAY0000006', 'Ăn tối tại Nhà Hàng Cá Bay View Biển', 'PLACE0000019', 'FOOD', 'AI', '18:30', '20:00', 700000, 'AI', 2, 'PLANNED'),
    ('ACT0000016', 'DAY0000007', 'Lặn ngắm san hô Khu bảo tồn biển Hòn Mun', 'PLACE0000018', 'SIGHTSEEING', 'AI', '08:30', '15:30', 1200000, 'AI', 0, 'PLANNED'),
    ('ACT0000017', 'DAY0000008', 'Tham quan Bảo Tàng Hải Dương Học', 'PLACE0000020', 'SIGHTSEEING', 'AI', '09:00', '11:00', 160000, 'AI', 0, 'PLANNED'),
    ('ACT0000018', 'DAY0000008', 'Thưởng thức hải sản Ngoc Trai Seafood', 'PLACE0000014', 'FOOD', 'AI', '18:00', '20:00', 950000, 'AI', 1, 'PLANNED'),
    ('ACT0000019', 'DAY0000009', 'Tắm biển Mỹ Khê và dạo công viên Biển Đông', NULL, 'SIGHTSEEING', 'USER', '16:00', '18:00', 0, 'USER', 0, 'PLANNED'),
    ('ACT0000020', 'DAY0000010', 'Chinh phục bán đảo Sơn Trà', NULL, 'SIGHTSEEING', 'USER', '08:00', '11:30', 200000, 'USER', 0, 'PLANNED');

-- 7. 20 Activity Alternatives (ALT0000001..ALT0000020 - photo_url lưu đường dẫn MinIO)
INSERT INTO activity_alternatives (id, activity_id, place_id, place_name, title, tier, tier_label, estimated_cost, rating, photo_url, is_selected)
VALUES
    ('ALT0000001', 'ACT0000002', 'PLACE0000006', 'Nhà Hàng Dân Tộc Quán Tam Đảo', 'Ăn trưa cơm niêu tiết kiệm tại Dân Tộc Quán', 'BUDGET', 'Tiết kiệm', 250000, 4.8, 'alternatives/ALT0000001/photo.jpg', false),
    ('ALT0000002', 'ACT0000002', 'PLACE0000008', 'Nhà Hàng Dương Xỉ', 'Bữa trưa đặc sản cân bằng tại Dương Xỉ', 'BALANCED', 'Cân bằng', 400000, 4.9, 'alternatives/ALT0000002/photo.jpg', false),
    ('ALT0000003', 'ACT0000002', 'PLACE0000010', 'MAY ROOFTOP & BBQ - Tiệm nướng TAM ĐẢO', 'Set nướng rooftop cao cấp ngắm thung lũng', 'PREMIUM', 'Cao cấp', 750000, 4.7, 'alternatives/ALT0000003/photo.jpg', false),
    ('ALT0000004', 'ACT0000004', 'PLACE0000011', 'Nhà Hàng Thiên Hương Tam Đảo', 'Bữa tối gia đình tại Thiên Hương', 'BUDGET', 'Tiết kiệm', 320000, 4.7, 'alternatives/ALT0000004/photo.jpg', false),
    ('ALT0000005', 'ACT0000004', 'PLACE0000002', 'Nhà Hàng Thông Đỏ Tam Đảo', 'Lẩu cá tầm và gà đồi tại Thông Đỏ', 'BALANCED', 'Cân bằng', 520000, 4.9, 'alternatives/ALT0000005/photo.jpg', false),
    ('ALT0000006', 'ACT0000004', 'PLACE0000008', 'Nhà Hàng Dương Xỉ', 'Tiệc tối sang trọng tại Nhà Hàng Dương Xỉ', 'PREMIUM', 'Cao cấp', 850000, 4.9, 'alternatives/ALT0000006/photo.jpg', false),
    ('ALT0000007', 'ACT0000005', 'PLACE0000005', 'Thị trấn Tam Đảo Mờ sương', 'Cà phê vỉa hè trung tâm thị trấn', 'BUDGET', 'Tiết kiệm', 70000, 4.4, 'alternatives/ALT0000007/photo.jpg', false),
    ('ALT0000008', 'ACT0000005', 'PLACE0000009', 'Cầu Mây Tam Đảo', 'Cà phê sáng ngắm mây tại Cầu Mây', 'BALANCED', 'Cân bằng', 150000, 4.4, 'alternatives/ALT0000008/photo.jpg', false),
    ('ALT0000009', 'ACT0000008', 'PLACE0000011', 'Nhà Hàng Thiên Hương Tam Đảo', 'Cơm phần tiết kiệm gần quảng trường', 'BUDGET', 'Tiết kiệm', 280000, 4.7, 'alternatives/ALT0000009/photo.jpg', false),
    ('ALT0000010', 'ACT0000008', 'PLACE0000002', 'Nhà Hàng Thông Đỏ Tam Đảo', 'Đặc sản núi rừng Thông Đỏ', 'BALANCED', 'Cân bằng', 450000, 4.9, 'alternatives/ALT0000010/photo.jpg', false),
    ('ALT0000011', 'ACT0000015', 'PLACE0000017', 'Chợ Đêm Nha Trang', 'Ăn tối hải sản bình dân Chợ Đêm', 'BUDGET', 'Tiết kiệm', 350000, 3.8, 'alternatives/ALT0000011/photo.jpg', false),
    ('ALT0000012', 'ACT0000015', 'PLACE0000016', 'Alpaca', 'Bữa tối phong cách Fusion tại Alpaca', 'BALANCED', 'Cân bằng', 650000, 4.8, 'alternatives/ALT0000012/photo.jpg', false),
    ('ALT0000013', 'ACT0000015', 'PLACE0000014', 'Ngoc Trai Seafood Restaurant - Since 2004', 'Tôm hùm và hải sản cao cấp Ngọc Trai', 'PREMIUM', 'Cao cấp', 1400000, 4.8, 'alternatives/ALT0000013/photo.jpg', false),
    ('ALT0000014', 'ACT0000018', 'PLACE0000016', 'Alpaca', 'Combo tối tiết kiệm tại Alpaca', 'BUDGET', 'Tiết kiệm', 420000, 4.8, 'alternatives/ALT0000014/photo.jpg', false),
    ('ALT0000015', 'ACT0000018', 'PLACE0000019', 'Nhà Hàng Cá Bay - View Biển', 'Hải sản tươi sống ngắm biển đêm', 'BALANCED', 'Cân bằng', 780000, 4.8, 'alternatives/ALT0000015/photo.jpg', false),
    ('ALT0000016', 'ACT0000018', 'PLACE0000012', 'Vinpearl Beachfront Nha Trang', 'Buffet hải sản 5 sao tại Vinpearl', 'PREMIUM', 'Cao cấp', 1800000, 4.9, 'alternatives/ALT0000016/photo.jpg', false),
    ('ALT0000017', 'ACT0000001', 'PLACE0000003', 'Cổng Trời Tam Đảo', 'Check-in bình minh Cổng Trời', 'BUDGET', 'Miễn phí', 0, 4.4, 'alternatives/ALT0000017/photo.jpg', false),
    ('ALT0000018', 'ACT0000001', 'PLACE0000007', 'Vườn quốc gia Tam Đảo', 'Khám phá rừng quốc gia sáng sớm', 'BALANCED', 'Cân bằng', 100000, 4.5, 'alternatives/ALT0000018/photo.jpg', false),
    ('ALT0000019', 'ACT0000013', 'PLACE0000015', 'Chùa Long Sơn', 'Tham quan miễn phí Chùa Long Sơn', 'BUDGET', 'Miễn phí', 0, 4.3, 'alternatives/ALT0000019/photo.jpg', false),
    ('ALT0000020', 'ACT0000013', 'PLACE0000020', 'Bảo Tàng Hải Dương Học', 'Tham quan Bảo tàng Hải Dương Học', 'BALANCED', 'Cân bằng', 160000, 4.2, 'alternatives/ALT0000020/photo.jpg', false);

-- 8. 20 Expenses (EXP0000001..EXP0000020)
INSERT INTO expenses (id, trip_id, activity_id, category, amount, currency, description, expense_date, source)
VALUES
    ('EXP0000001', 'TRIP0000001', 'ACT0000002', 'FOOD', 420000, 'VND', 'Bữa trưa gà đồi và ngọn su su xào tại Thông Đỏ', '2026-11-23', 'FORM'),
    ('EXP0000002', 'TRIP0000001', 'ACT0000004', 'FOOD', 580000, 'VND', 'Set nướng BBQ buổi tối cho 2 người', '2026-11-23', 'FORM'),
    ('EXP0000003', 'TRIP0000001', 'ACT0000005', 'FOOD', 135000, 'VND', 'Cà phê sữa đá và bánh ngọt tại La May', '2026-11-24', 'CHAT'),
    ('EXP0000004', 'TRIP0000001', 'ACT0000006', 'ACTIVITIES', 80000, 'VND', 'Vé vào cổng Cầu Mây Tam Đảo', '2026-11-24', 'FORM'),
    ('EXP0000005', 'TRIP0000001', NULL, 'TRANSPORTATION', 350000, 'VND', 'Xe limousine khứ hồi Hà Nội - Tam Đảo', '2026-11-23', 'FORM'),
    ('EXP0000006', 'TRIP0000001', NULL, 'ACCOMMODATION', 750000, 'VND', 'Phòng homestay view núi 1 đêm', '2026-11-23', 'FORM'),
    ('EXP0000007', 'TRIP0000002', NULL, 'TRANSPORTATION', 280000, 'VND', 'Thuê xe máy và xăng di chuyển', '2026-11-26', 'FORM'),
    ('EXP0000008', 'TRIP0000002', NULL, 'ACCOMMODATION', 900000, 'VND', 'Khách sạn gần quảng trường 1 đêm', '2026-11-26', 'FORM'),
    ('EXP0000009', 'TRIP0000003', 'ACT0000011', 'ACCOMMODATION', 1450000, 'VND', 'Đặt cọc đêm đầu tiên tại Nha Trang', '2026-11-26', 'FORM'),
    ('EXP0000010', 'TRIP0000003', 'ACT0000013', 'ACTIVITIES', 120000, 'VND', 'Vé tham quan Tháp Bà Ponagar (4 người)', '2026-11-27', 'FORM'),
    ('EXP0000011', 'TRIP0000003', 'ACT0000015', 'FOOD', 680000, 'VND', 'Bữa tối hải sản tươi tại Nhà Hàng Cá Bay', '2026-11-27', 'CHAT'),
    ('EXP0000012', 'TRIP0000004', NULL, 'TRANSPORTATION', 1200000, 'VND', 'Vé máy bay khứ hồi tới Đà Nẵng', '2026-12-05', 'FORM'),
    ('EXP0000013', 'TRIP0000005', NULL, 'ACCOMMODATION', 1800000, 'VND', 'Boutique hotel phố cổ Hội An', '2026-12-10', 'FORM'),
    ('EXP0000014', 'TRIP0000006', NULL, 'FOOD', 320000, 'VND', 'Bún bò Huế, bánh bèo và chè cung đình', '2026-12-14', 'FORM'),
    ('EXP0000015', 'TRIP0000007', NULL, 'FOOD', 290000, 'VND', 'Phở Bát Đàn và cà phê trứng Phố cổ', '2026-12-18', 'FORM'),
    ('EXP0000016', 'TRIP0000008', NULL, 'ACTIVITIES', 3200000, 'VND', 'Đặt tour du thuyền Hạ Long 2N1Đ', '2026-12-22', 'FORM'),
    ('EXP0000017', 'TRIP0000009', NULL, 'ACTIVITIES', 850000, 'VND', 'Vé cáp treo Fansipan', '2026-12-26', 'FORM'),
    ('EXP0000018', 'TRIP0000010', NULL, 'ACTIVITIES', 250000, 'VND', 'Vé đò khu du lịch sinh thái Tràng An', '2027-01-02', 'FORM'),
    ('EXP0000019', 'TRIP0000012', NULL, 'SHOPPING', 450000, 'VND', 'Mua dâu tây và trà atiso làm quà Đà Lạt', '2027-01-11', 'FORM'),
    ('EXP0000020', 'TRIP0000013', NULL, 'FOOD', 950000, 'VND', 'Bữa tối gỏi cá trích và ghẹ Hàm Ninh', '2027-01-16', 'FORM');

-- 9. 20 Checklist Items (CHK0000001..CHK0000020)
INSERT INTO trip_checklist_items (id, trip_id, kind, title, category, due_date, is_done, source, reason, order_index)
VALUES
    ('CHK0000001', 'TRIP0000001', 'PACK', 'Áo khoác gió giữ ấm buổi tối', 'CLOTHING', '2026-11-22', true, 'SUGGESTED', 'Nhiệt độ ban đêm ở Tam Đảo xuống dưới 15°C', 0),
    ('CHK0000002', 'TRIP0000001', 'PACK', 'Giày thể thao chống trượt', 'CLOTHING', '2026-11-22', true, 'SUGGESTED', 'Đường dốc và bậc đá nhiều sương ẩm', 1),
    ('CHK0000003', 'TRIP0000001', 'TODO', 'Đặt trước xe limousine khứ hồi', 'DOCUMENTS', '2026-11-21', true, 'USER', 'Tránh hết chỗ dịp cuối tuần', 2),
    ('CHK0000004', 'TRIP0000002', 'PACK', 'Ô gấp gọn hoặc áo mưa mỏng', 'OTHER', '2026-11-25', false, 'SUGGESTED', 'Khả năng có sương mù và mưa nhẹ', 0),
    ('CHK0000005', 'TRIP0000003', 'PACK', 'Kem chống nắng SPF 50+ chống nước', 'HEALTH', '2026-11-25', true, 'SUGGESTED', 'Nha Trang nhiều nắng khi tham gia hoạt động biển', 0),
    ('CHK0000006', 'TRIP0000003', 'PACK', 'Đồ bơi và kính lặn', 'CLOTHING', '2026-11-25', true, 'USER', 'Chuẩn bị cho tour đảo Hòn Mun', 1),
    ('CHK0000007', 'TRIP0000003', 'PACK', 'Túi chống nước cho điện thoại', 'ELECTRONICS', '2026-11-25', false, 'SUGGESTED', 'Bảo vệ thiết bị khi đi ca nô ra đảo', 2),
    ('CHK0000008', 'TRIP0000003', 'TODO', 'Kiểm tra lịch tàu ca nô ra Hòn Mun', 'DOCUMENTS', '2026-11-24', false, 'AI', 'Đảm bảo đúng giờ xuất bến buổi sáng', 3),
    ('CHK0000009', 'TRIP0000004', 'PACK', 'CCCD gắn chip để nhận phòng & đi máy bay', 'DOCUMENTS', '2026-12-04', false, 'SUGGESTED', 'Giấy tờ bắt buộc khi làm thủ tục hàng không', 0),
    ('CHK0000010', 'TRIP0000005', 'PACK', 'Trang phục sáng màu chụp ảnh phố cổ', 'CLOTHING', '2026-12-09', false, 'USER', 'Phù hợp khung cảnh đèn lồng Hội An', 0),
    ('CHK0000011', 'TRIP0000006', 'PACK', 'Trang phục lịch sự khi vào Đại Nội & lăng tẩm', 'CLOTHING', '2026-12-13', false, 'SUGGESTED', 'Quy định trang phục tại khu di tích cố đô', 0),
    ('CHK0000012', 'TRIP0000007', 'PACK', 'Pin sạc dự phòng 10.000 mAh', 'ELECTRONICS', '2026-12-17', false, 'SUGGESTED', 'Chụp ảnh và tra bản đồ cả ngày', 0),
    ('CHK0000013', 'TRIP0000008', 'PACK', 'Thuốc chống say sóng', 'HEALTH', '2026-12-21', false, 'SUGGESTED', 'Phòng trường hợp sóng nhẹ trên vịnh', 0),
    ('CHK0000014', 'TRIP0000009', 'PACK', 'Áo giữ nhiệt và găng tay len', 'CLOTHING', '2026-12-25', false, 'SUGGESTED', 'Đỉnh Fansipan mùa đông rất lạnh và có gió', 0),
    ('CHK0000015', 'TRIP0000010', 'PACK', 'Mũ rộng vành và nước uống cá nhân', 'HEALTH', '2027-01-01', false, 'SUGGESTED', 'Leo 500 bậc đá Hang Múa', 0),
    ('CHK0000016', 'TRIP0000011', 'TODO', 'Nạp thẻ thanh toán không tiền mặt', 'DOCUMENTS', '2027-01-04', false, 'USER', 'Tiện thanh toán quán cà phê và vé tham quan', 0),
    ('CHK0000017', 'TRIP0000012', 'PACK', 'Áo len ấm và khăn choàng Đà Lạt', 'CLOTHING', '2027-01-09', false, 'SUGGESTED', 'Sáng sớm săn mây nhiệt độ khoảng 13°C', 0),
    ('CHK0000018', 'TRIP0000013', 'TODO', 'Đặt trước vé cáp treo Hòn Thơm', 'DOCUMENTS', '2027-01-14', false, 'AI', 'Tiết kiệm thời gian xếp hàng mua vé tại ga', 0),
    ('CHK0000019', 'TRIP0000014', 'PACK', 'Thuốc xịt côn trùng dịu nhẹ', 'HEALTH', '2027-01-19', false, 'USER', 'Sử dụng vào buổi chiều tối ven biển', 0),
    ('CHK0000020', 'TRIP0000020', 'PACK', 'Giấy phép lái xe & bảo hộ phượt', 'DOCUMENTS', '2027-02-19', false, 'SUGGESTED', 'Bắt buộc khi thuê xe máy chạy đèo Hà Giang', 0);

-- 10. 20 Conversations (CONV0000001..CONV0000020)
INSERT INTO conversations (id, user_id, trip_id, title)
VALUES
    ('CONV0000001', 'USER0000001', 'TRIP0000001', 'Gợi ý lịch trình Tam Đảo 2N1Đ'),
    ('CONV0000002', 'USER0000001', 'TRIP0000002', 'Hỏi quán cà phê săn mây Tam Đảo'),
    ('CONV0000003', 'USER0000003', 'TRIP0000003', 'Tối ưu lịch trình Nha Trang theo ngân sách 5 triệu'),
    ('CONV0000004', 'USER0000002', 'TRIP0000004', 'Sắp xếp tuyến đường Đà Nẵng ngày 1'),
    ('CONV0000005', 'USER0000004', 'TRIP0000005', 'Gợi ý nhà hàng view sông Hoài Hội An'),
    ('CONV0000006', 'USER0000005', 'TRIP0000006', 'Lịch trình tham quan lăng tẩm Huế'),
    ('CONV0000007', 'USER0000006', 'TRIP0000007', 'Gợi ý các quán phở ngon Phố cổ'),
    ('CONV0000008', 'USER0000007', 'TRIP0000008', 'Chuẩn bị hành lý đi du thuyền Hạ Long'),
    ('CONV0000009', 'USER0000008', 'TRIP0000009', 'Xem thời tiết Sa Pa cuối tháng 12'),
    ('CONV0000010', 'USER0000009', 'TRIP0000010', 'Cân đối giờ đi Tràng An và Hang Múa'),
    ('CONV0000011', 'USER0000010', 'TRIP0000011', 'Gợi ý điểm tham quan buổi tối Sài Gòn'),
    ('CONV0000012', 'USER0000011', 'TRIP0000012', 'Tìm homestay view thông Đà Lạt'),
    ('CONV0000013', 'USER0000012', 'TRIP0000013', 'Lịch đi Phú Quốc 4 ngày thư giãn'),
    ('CONV0000014', 'USER0000013', 'TRIP0000014', 'Kinh nghiệm đi Kỳ Co bằng cano'),
    ('CONV0000015', 'USER0000014', 'TRIP0000015', 'Giờ đi chợ nổi Cái Răng đẹp nhất'),
    ('CONV0000016', 'USER0000015', 'TRIP0000016', 'Quán bánh khọt chuẩn vị Vũng Tàu'),
    ('CONV0000017', 'USER0000016', 'TRIP0000017', 'Thuê xe jeep Bàu Trắng bình minh'),
    ('CONV0000018', 'USER0000017', 'TRIP0000018', 'Thông tin chuyến bay ra Côn Đảo'),
    ('CONV0000019', 'USER0000018', 'TRIP0000019', 'Lịch trình chèo kayak Vịnh Lan Hạ'),
    ('CONV0000020', 'USER0000019', 'TRIP0000020', 'Lưu ý an toàn khi chạy đèo Mã Pí Lèng');

-- 11. 20 Messages (MSG0000001..MSG0000020)
INSERT INTO messages (id, conversation_id, role, content, token_usage)
VALUES
    ('MSG0000001', 'CONV0000001', 'USER', 'Gợi ý giúp mình lịch trình Tam Đảo 2 ngày 1 đêm nhẹ nhàng', '{"promptTokens": 120, "completionTokens": 0}'),
    ('MSG0000002', 'CONV0000001', 'ASSISTANT', 'Mình đã tổng hợp các điểm Nhà thờ Đá, Cổng Trời và quán Thông Đỏ phù hợp ngân sách.', '{"promptTokens": 120, "completionTokens": 240}'),
    ('MSG0000003', 'CONV0000002', 'USER', 'Buổi sáng ở Tam Đảo nên uống cà phê ở đâu ngắm mây đẹp?', '{"promptTokens": 95, "completionTokens": 0}'),
    ('MSG0000004', 'CONV0000002', 'ASSISTANT', 'La May Coffee & Tea và khu vực Cầu Mây là hai điểm ngắm thung lũng mây lý tưởng.', '{"promptTokens": 95, "completionTokens": 180}'),
    ('MSG0000005', 'CONV0000003', 'USER', 'Lập lịch trình Nha Trang 7 ngày 6 đêm trong tầm ngân sách 5 triệu', '{"promptTokens": 140, "completionTokens": 0}'),
    ('MSG0000006', 'CONV0000003', 'ASSISTANT', 'Mình đã cân chỉnh các điểm tham quan miễn phí như Chùa Long Sơn xen kẽ Hòn Mun để giữ ngân sách.', '{"promptTokens": 140, "completionTokens": 310}'),
    ('MSG0000007', 'CONV0000004', 'USER', 'Tối ưu lại thứ tự tham quan ngày 1 ở Đà Nẵng cho đỡ đi vòng', NULL),
    ('MSG0000008', 'CONV0000004', 'ASSISTANT', 'Thứ tự hợp lý là bãi biển Mỹ Khê buổi chiều rồi di chuyển qua cầu Rồng buổi tối.', NULL),
    ('MSG0000009', 'CONV0000005', 'USER', 'Có quán cao lầu nào ngon ở trung tâm phố cổ Hội An không?', NULL),
    ('MSG0000010', 'CONV0000005', 'ASSISTANT', 'Bạn có thể tham khảo khu phố Trần Phú hoặc các quán gia truyền gần Chùa Cầu.', NULL),
    ('MSG0000011', 'CONV0000006', 'USER', 'Đi Huế 3 ngày nên ưu tiên những lăng tẩm nào?', NULL),
    ('MSG0000012', 'CONV0000006', 'ASSISTANT', 'Lăng Khải Định, lăng Minh Mạng và lăng Tự Đức là ba điểm tiêu biểu nhất.', NULL),
    ('MSG0000013', 'CONV0000007', 'USER', 'Gợi ý lịch ăn uống phố cổ Hà Nội trong 1 buổi tối', NULL),
    ('MSG0000014', 'CONV0000007', 'ASSISTANT', 'Bạn có thể bắt đầu bằng bún chả, dạo Hồ Gươm và kết thúc bằng cà phê trứng.', NULL),
    ('MSG0000015', 'CONV0000008', 'USER', 'Đi du thuyền Hạ Long tháng 12 cần mang áo ấm không?', NULL),
    ('MSG0000016', 'CONV0000008', 'ASSISTANT', 'Ban đêm trên vịnh có gió lạnh khoảng 14-17°C, bạn nên mang theo áo khoác gió.', NULL),
    ('MSG0000017', 'CONV0000009', 'USER', 'Thời tiết Sa Pa cuối tháng 12 thường như thế nào?', NULL),
    ('MSG0000018', 'CONV0000009', 'ASSISTANT', 'Trời lạnh sâu và nhiều sương mù, buổi sáng sớm trên đỉnh Fansipan có thể dưới 5°C.', NULL),
    ('MSG0000019', 'CONV0000010', 'USER', 'Đi Tràng An buổi sáng hay Hang Múa buổi sáng thì hợp lý hơn?', NULL),
    ('MSG0000020', 'CONV0000010', 'ASSISTANT', 'Nên đi đò Tràng An buổi sáng khi trời mát và leo Hang Múa vào xế chiều ngắm hoàng hôn.', NULL);

-- 12. 20 AI Proposals (PROP0000001..PROP0000020)
INSERT INTO ai_proposals (id, trip_id, conversation_id, message_id, summary, changes_json, estimated_cost_delta, status, kind, applied_seq, expires_at, applied_at)
VALUES
    ('PROP0000001', 'TRIP0000001', 'CONV0000001', 'MSG0000002', 'Thêm hoạt động ngắm cảnh Cổng Trời và BBQ buổi tối ngày 1', '[{"op":"ADD","day":1,"title":"Ngắm cảnh Cổng Trời Tam Đảo"}]', 600000, 'APPLIED', 'ITINERARY', 1, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000002', 'TRIP0000002', 'CONV0000002', 'MSG0000004', 'Gợi ý dạo Quảng trường Tam Đảo và ăn trưa Nhà Hàng Dương Xỉ', '[{"op":"ADD","day":1,"title":"Dạo Quảng trường Thị trấn Tam Đảo"}]', 400000, 'APPLIED', 'ITINERARY', 2, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000003', 'TRIP0000003', 'CONV0000003', 'MSG0000006', 'Sinh lịch trình Nha Trang cân đối ngân sách 5 triệu VND', '[{"op":"ADD","day":1,"title":"Nhận phòng Vinpearl Beachfront"}]', 6250000, 'APPLIED', 'ITINERARY', 3, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000004', 'TRIP0000003', 'CONV0000003', 'MSG0000006', 'Đề xuất bổ sung ăn tối hải sản Nhà Hàng Cá Bay', '[{"op":"ADD","day":2,"title":"Ăn tối tại Nhà Hàng Cá Bay View Biển"}]', 700000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000005', 'TRIP0000004', 'CONV0000004', 'MSG0000008', 'Tối ưu thứ tự các điểm biển Mỹ Khê - Sơn Trà', '[{"op":"REORDER","day":1}]', 0, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000006', 'TRIP0000005', 'CONV0000005', 'MSG0000010', 'Thêm bữa tối cao lầu tại phố cổ Hội An', '[{"op":"ADD","day":1,"title":"Thưởng thức cao lầu Hội An"}]', 250000, 'REJECTED', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000007', 'TRIP0000006', 'CONV0000006', 'MSG0000012', 'Bổ sung điểm tham quan Lăng Khải Định vào ngày 2', '[{"op":"ADD","day":2,"title":"Tham quan Lăng Khải Định"}]', 150000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000008', 'TRIP0000007', 'CONV0000007', 'MSG0000014', 'Thêm lịch đi bộ Hồ Gươm buổi tối', '[{"op":"ADD","day":1,"title":"Dạo phố đi bộ Hồ Gươm"}]', 0, 'APPLIED', 'ITINERARY', 4, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000009', 'TRIP0000008', 'CONV0000008', 'MSG0000016', 'Ghi nhận chi phí đặt tour du thuyền Hạ Long', '[{"op":"LOG_EXPENSE","amount":3200000}]', 3200000, 'APPLIED', 'EXPENSE', 5, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000010', 'TRIP0000009', 'CONV0000009', 'MSG0000018', 'Điều chỉnh giờ lên đỉnh Fansipan tránh sương dày', '[{"op":"UPDATE","day":2,"startTime":"09:00"}]', 0, 'EXPIRED', 'ITINERARY', NULL, NOW() - INTERVAL '10 minutes', NULL),
    ('PROP0000011', 'TRIP0000010', 'CONV0000010', 'MSG0000020', 'Sắp xếp Tràng An buổi sáng, Hang Múa buổi chiều', '[{"op":"REORDER","day":1}]', 0, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000012', 'TRIP0000011', 'CONV0000011', NULL, 'Thêm quán cà phê phố đi bộ Nguyễn Huệ', '[{"op":"ADD","day":1,"title":"Uống cà phê phố đi bộ Nguyễn Huệ"}]', 160000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000013', 'TRIP0000012', 'CONV0000012', NULL, 'Thêm hoạt động săn mây đồi chè Cầu Đất sáng sớm', '[{"op":"ADD","day":2,"title":"Săn mây Cầu Đất"}]', 100000, 'APPLIED', 'ITINERARY', 6, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000014', 'TRIP0000013', 'CONV0000013', NULL, 'Gợi ý ngắm hoàng hôn Sunset Sanato Phú Quốc', '[{"op":"ADD","day":1,"title":"Ngắm hoàng hôn Sunset Sanato"}]', 200000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000015', 'TRIP0000014', 'CONV0000014', NULL, 'Thêm tour cano bãi Kỳ Co', '[{"op":"ADD","day":2,"title":"Cano khám phá bãi Kỳ Co"}]', 650000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000016', 'TRIP0000015', 'CONV0000015', NULL, 'Cập nhật giờ xuất phát chợ nổi Cái Răng lúc 05:30', '[{"op":"UPDATE","day":1,"startTime":"05:30"}]', 0, 'APPLIED', 'ITINERARY', 7, NOW() + INTERVAL '30 minutes', NOW()),
    ('PROP0000017', 'TRIP0000016', 'CONV0000016', NULL, 'Thêm ăn sáng bánh khọt Cô Ba Vũng Tàu', '[{"op":"ADD","day":1,"title":"Bánh khọt Vũng Tàu"}]', 180000, 'REJECTED', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000018', 'TRIP0000017', 'CONV0000017', NULL, 'Thêm trải nghiệm trượt cát Mũi Né', '[{"op":"ADD","day":1,"title":"Trượt cát Đồi Cát Bay"}]', 120000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000019', 'TRIP0000018', 'CONV0000018', NULL, 'Gợi ý viếng nghĩa trang Hàng Dương buổi tối', '[{"op":"ADD","day":1,"title":"Viếng nghĩa trang Hàng Dương"}]', 0, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL),
    ('PROP0000020', 'TRIP0000019', 'CONV0000019', NULL, 'Thêm hoạt động chèo kayak Hang Sáng Tối', '[{"op":"ADD","day":2,"title":"Chèo kayak Vịnh Lan Hạ"}]', 350000, 'PENDING', 'ITINERARY', NULL, NOW() + INTERVAL '30 minutes', NULL);

-- 13. 20 AI Tool Executions (TOOL0000001..TOOL0000020)
INSERT INTO ai_tool_executions (id, conversation_id, message_id, trip_id, user_id, tool_name, arguments, status, execution_time_ms)
VALUES
    ('TOOL0000001', 'CONV0000001', 'MSG0000002', 'TRIP0000001', 'USER0000001', 'getTripOverview', '{"tripId":"TRIP0000001"}', 'OK', 42),
    ('TOOL0000002', 'CONV0000001', 'MSG0000002', 'TRIP0000001', 'USER0000001', 'getWeatherForecast', '{"destination":"Tam Đảo"}', 'OK', 310),
    ('TOOL0000003', 'CONV0000001', 'MSG0000002', 'TRIP0000001', 'USER0000001', 'searchRealPlaces', '{"query":"Tam Đảo"}', 'OK', 485),
    ('TOOL0000004', 'CONV0000001', 'MSG0000002', 'TRIP0000001', 'USER0000001', 'getDestinationKnowledge', '{"destination":"Tam Đảo"}', 'OK', 28),
    ('TOOL0000005', 'CONV0000002', 'MSG0000004', 'TRIP0000002', 'USER0000001', 'searchRealPlaces', '{"query":"cà phê Tam Đảo"}', 'OK', 390),
    ('TOOL0000006', 'CONV0000003', 'MSG0000006', 'TRIP0000003', 'USER0000003', 'getBudgetSummary', '{"tripId":"TRIP0000003"}', 'OK', 35),
    ('TOOL0000007', 'CONV0000003', 'MSG0000006', 'TRIP0000003', 'USER0000003', 'searchRealPlaces', '{"query":"Nha Trang"}', 'OK', 520),
    ('TOOL0000008', 'CONV0000003', 'MSG0000006', 'TRIP0000003', 'USER0000003', 'proposeItineraryChanges', '{"tripId":"TRIP0000003"}', 'OK', 64),
    ('TOOL0000009', 'CONV0000004', 'MSG0000008', 'TRIP0000004', 'USER0000002', 'optimizeDayRoute', '{"dayNumber":1}', 'OK', 52),
    ('TOOL0000010', 'CONV0000004', 'MSG0000008', 'TRIP0000004', 'USER0000002', 'calculateDistance', '{"from":"Mỹ Khê","to":"Cầu Rồng"}', 'OK', 15),
    ('TOOL0000011', 'CONV0000005', 'MSG0000010', 'TRIP0000005', 'USER0000004', 'searchRealPlaces', '{"query":"cao lầu Hội An"}', 'OK', 412),
    ('TOOL0000012', 'CONV0000006', 'MSG0000012', 'TRIP0000006', 'USER0000005', 'getDestinationKnowledge', '{"destination":"Huế"}', 'OK', 24),
    ('TOOL0000013', 'CONV0000007', 'MSG0000014', 'TRIP0000007', 'USER0000006', 'searchRealPlaces', '{"query":"phở Hà Nội"}', 'OK', 375),
    ('TOOL0000014', 'CONV0000008', 'MSG0000016', 'TRIP0000008', 'USER0000007', 'suggestChecklistItems', '{"tripId":"TRIP0000008"}', 'OK', 88),
    ('TOOL0000015', 'CONV0000009', 'MSG0000018', 'TRIP0000009', 'USER0000008', 'getWeatherForecast', '{"destination":"Sa Pa"}', 'OK', 295),
    ('TOOL0000016', 'CONV0000010', 'MSG0000020', 'TRIP0000010', 'USER0000009', 'optimizeDayRoute', '{"dayNumber":1}', 'OK', 47),
    ('TOOL0000017', 'CONV0000011', NULL, 'TRIP0000011', 'USER0000010', 'getTripOverview', '{"tripId":"TRIP0000011"}', 'OK', 31),
    ('TOOL0000018', 'CONV0000012', NULL, 'TRIP0000012', 'USER0000011', 'searchRealPlaces', '{"query":"homestay Đà Lạt"}', 'OK', 430),
    ('TOOL0000019', 'CONV0000013', NULL, 'TRIP0000013', 'USER0000012', 'getBudgetSummary', '{"tripId":"TRIP0000013"}', 'OK', 29),
    ('TOOL0000020', 'CONV0000014', NULL, 'TRIP0000014', 'USER0000013', 'getWeatherForecast', '{"destination":"Quy Nhơn"}', 'ERROR', 1200);

-- 14. 20 Destination Knowledge (KNOW0000001..KNOW0000020)
INSERT INTO destination_knowledge (id, destination_id, destination_name, category, title, content, place_name, source_name, tags, priority, is_active)
VALUES
    ('KNOW0000001', 'DEST0000016', 'Tam Đảo', 'TRANSPORT', 'Phương tiện leo đèo & Di chuyển nội thị trấn Tam Đảo', 'Đường đèo dốc gắt, ưu tiên xe ga khỏe hoặc xe limousine lên thẳng quảng trường.', 'Dốc Tam Đảo', 'Cộng đồng TripMind', '["tam-dao","xe-co","an-toan"]', 3, true),
    ('KNOW0000002', 'DEST0000016', 'Tam Đảo', 'WARNING', 'Chú ý đường một chiều khu vực quảng trường Tam Đảo', 'Cuối tuần lực lượng chức năng phân luồng một chiều quanh quảng trường, cần gửi xe đúng bãi.', 'Quảng trường Tam Đảo', 'Cộng đồng TripMind', '["tam-dao","luu-y"]', 3, true),
    ('KNOW0000003', 'DEST0000016', 'Tam Đảo', 'FOOD', 'Thưởng thức gà đồi bọc đất và ngọn su su xào tỏi', 'Nên hỏi giá trước khi gọi món tại các quán có bảng giá niêm yết rõ ràng như Thông Đỏ.', 'Nhà Hàng Thông Đỏ', 'Nguyễn Anh Tuấn', '["tam-dao","am-thuc"]', 2, true),
    ('KNOW0000004', 'DEST0000016', 'Tam Đảo', 'SIGHTSEEING', 'Check-in Quảng Trường & Nhà Thờ Đá buổi sáng sớm', 'Nên có mặt từ 06:30–08:00 để chụp ảnh thoáng người và có sương nhẹ lãng mạn.', 'Nhà thờ Tam Đảo', 'Trần Song Hào', '["tam-dao","check-in"]', 2, true),
    ('KNOW0000005', 'DEST0000016', 'Tam Đảo', 'TIP', 'Ngắm mây đẹp nhất tại La May và Cầu Mây', 'Mùa thu đông có biển mây dày vào sáng sớm sau các đêm trời lặng gió.', 'La May Coffee & Tea', 'Cộng đồng TripMind', '["tam-dao","san-may"]', 2, true),
    ('KNOW0000006', 'DEST0000010', 'Nha Trang', 'SIGHTSEEING', 'Tham quan Tháp Bà Ponagar trước 9h sáng', 'Buổi sáng nắng dịu, ít đoàn khách du lịch giúp dễ chụp ảnh tháp Chăm cổ.', 'Tháp Bà Ponagar', 'Lê Thu Thảo', '["nha-trang","di-tich"]', 2, true),
    ('KNOW0000007', 'DEST0000010', 'Nha Trang', 'FOOD', 'Ăn hải sản tươi sống khu vực bờ kè và Trần Phú', 'Chọn quán có bể hải sản niêm yết giá theo cân để tránh chênh lệch giá.', 'Ngoc Trai Seafood', 'Phạm Minh Đức', '["nha-trang","hai-san"]', 2, true),
    ('KNOW0000008', 'DEST0000010', 'Nha Trang', 'WARNING', 'Mang giày đế bệt và trang phục kín khi vào Chùa Long Sơn', 'Chùa có 152 bậc thang đá lên tượng Kim Thân Phật Tổ, cần trang phục lịch sự.', 'Chùa Long Sơn', 'Hoàng Mai Linh', '["nha-trang","luu-y"]', 2, true),
    ('KNOW0000009', 'DEST0000001', 'Da Nang', 'SIGHTSEEING', 'Xem Cầu Rồng phun lửa tối cuối tuần', 'Cầu Rồng phun lửa và nước vào 21:00 tối thứ Sáu, thứ Bảy và Chủ Nhật hàng tuần.', 'Cầu Rồng Đà Nẵng', 'Cộng đồng TripMind', '["da-nang","cuoi-tuan"]', 3, true),
    ('KNOW0000010', 'DEST0000002', 'Hoi An', 'TIP', 'Dạo Phố cổ Hội An vào tối 14 Âm lịch', 'Đèn lồng được thắp sáng rực rỡ nhất toàn khu phố cổ và ít xe cơ giới qua lại.', 'Phố cổ Hội An', 'Cộng đồng TripMind', '["hoi-an","den-long"]', 2, true),
    ('KNOW0000011', 'DEST0000003', 'Hue', 'FOOD', 'Trải nghiệm ẩm thực bình dân buổi chiều tại Huế', 'Khu vực đường Nguyễn Công Trứ và Phạm Hồng Thái nổi tiếng với bánh bèo, nậm, lọc.', 'Trung tâm Huế', 'Cộng đồng TripMind', '["hue","am-thuc"]', 1, true),
    ('KNOW0000012', 'DEST0000004', 'Hanoi', 'TIP', 'Phố đi bộ Hồ Gươm mở từ tối thứ Sáu đến Chủ Nhật', 'Thích hợp dạo mát, thưởng thức kem Tràng Tiền và nghe biểu diễn đường phố.', 'Hồ Hoàn Kiếm', 'Cộng đồng TripMind', '["ha-noi","pho-di-bo"]', 2, true),
    ('KNOW0000013', 'DEST0000005', 'Ha Long', 'WARNING', 'Kiểm tra thời tiết trước khi đặt tàu thăm vịnh Hạ Long', 'Khi có áp thấp hoặc gió mạnh, cảng vụ có thể tạm dừng cấp lệnh xuất bến.', 'Cảng tàu Tuần Châu', 'Đỗ Hải Yến', '["ha-long","thoi-tiet"]', 3, true),
    ('KNOW0000014', 'DEST0000006', 'Sa Pa', 'TIP', 'Chuẩn bị giày chống nước và áo ấm khi đi Sa Pa', 'Nhiệt độ trên đỉnh Fansipan thường thấp hơn trung tâm thị xã từ 6 đến 8°C.', 'Đỉnh Fansipan', 'Vũ Đình Khôi', '["sa-pa","fansipan"]', 2, true),
    ('KNOW0000015', 'DEST0000007', 'Ninh Binh', 'SIGHTSEEING', 'Đi tuyến 2 hoặc tuyến 3 khu du lịch Tràng An', 'Tuyến 2 kết hợp hang động đẹp và phim trường cổ; nên xuất phát lúc 07:30 sáng.', 'Bến thuyền Tràng An', 'Bùi Thanh Hằng', '["ninh-binh","trang-an"]', 2, true),
    ('KNOW0000016', 'DEST0000008', 'Ho Chi Minh City', 'TRANSPORT', 'Di chuyển bằng tuyến Metro số 1 hoặc xe buýt sông', 'Trải nghiệm ngắm thành phố từ bến Bạch Đằng hoặc kết nối nhanh tới Thủ Đức.', 'Bến Bạch Đằng', 'Đặng Tiến Dũng', '["tphcm","giao-thong"]', 1, true),
    ('KNOW0000017', 'DEST0000009', 'Da Lat', 'SIGHTSEEING', 'Ngắm bình minh đồi chè Cầu Đất lúc 05:30', 'Nên mặc nhiều lớp áo mỏng dễ cởi khi nắng lên vào khoảng 08:30 sáng.', 'Đồi chè Cầu Đất', 'Dương Thu Trang', '["da-lat","san-may"]', 2, true),
    ('KNOW0000018', 'DEST0000011', 'Phu Quoc', 'SIGHTSEEING', 'Mùa đẹp nhất ở Phú Quốc từ tháng 11 đến tháng 4', 'Biển êm, nước trong xanh ở cả Bãi Sao lẫn khu vực Bắc đảo.', 'Bãi Sao Phú Quốc', 'Lý Gia Bảo', '["phu-quoc","mua-dep"]', 3, true),
    ('KNOW0000019', 'DEST0000012', 'Quy Nhon', 'WARNING', 'Gió ở Eo Gió rất mạnh vào buổi trưa', 'Cần giữ chắc mũ nón và mang kính râm khi đứng trên cầu lan can ven biển.', 'Eo Gió Quy Nhơn', 'Cộng đồng TripMind', '["quy-nhon","luu-y"]', 2, true),
    ('KNOW0000020', 'DEST0000020', 'Hà Giang', 'WARNING', 'Tuyệt đối kiểm tra phanh xe trước khi đổ đèo Hà Giang', 'Sử dụng số thấp khi xuống dốc dài tại đèo Thẩm Mã và Mã Pí Lèng.', 'Đèo Mã Pí Lèng', 'Mai Hoàng Yến', '["ha-giang","an-toan"]', 3, true);

-- 15. 20 Blog Posts (POST0000001..POST0000020 - photo_urls lưu mảng MinIO paths)
INSERT INTO blog_posts (id, user_id, trip_id, destination_name, title, content, photo_urls, upvote_count, comment_count, converted_to_knowledge_id)
VALUES
    ('POST0000001', 'USER0000002', 'TRIP0000001', 'Tam Đảo', 'Kinh nghiệm du lịch Tam Đảo tự túc: Đổ đèo an toàn & lịch trình 2 ngày', 'Chia sẻ chi tiết giờ xuất phát từ Hà Nội, quán Thông Đỏ, Nhà thờ Đá và kinh nghiệm săn mây buổi sáng tại Cầu Mây không lo chặt chém.', '["posts/POST0000001/cover.jpg", "posts/POST0000001/photo-1.jpg"]'::jsonb, 2, 2, 'KNOW0000001'),
    ('POST0000002', 'USER0000003', 'TRIP0000003', 'Nha Trang', 'Review chuyến đi Nha Trang tiết kiệm với chi phí hợp lý cho nhóm bạn', 'Lịch trình tham quan Tháp Bà Ponagar, Chùa Long Sơn, lặn san hô Hòn Mun và các quán hải sản tươi ngon giá niêm yết tại Trần Phú.', '["posts/POST0000002/cover.jpg", "posts/POST0000002/photo-1.jpg"]'::jsonb, 2, 2, 'KNOW0000006'),
    ('POST0000003', 'USER0000001', 'TRIP0000002', 'Tam Đảo', 'Cuối tuần trốn nóng tại Tam Đảo: Top quán cà phê ngắm mây cực đẹp', 'Tổng hợp góc ngồi view thung lũng tại La May Coffee & Tea và kinh nghiệm đặt phòng sớm dịp cuối tuần.', '["posts/POST0000003/cover.jpg"]'::jsonb, 1, 1, 'KNOW0000005'),
    ('POST0000004', 'USER0000004', 'TRIP0000005', 'Hội An', '3 ngày chậm rãi ở Hội An: Phố cổ bình minh và thả đèn hoa đăng', 'Buổi sáng phố cổ rất vắng vẻ, thích hợp đạp xe qua cánh đồng lúa và thưởng thức cao lầu truyền thống.', '["posts/POST0000004/cover.jpg"]'::jsonb, 1, 1, 'KNOW0000010'),
    ('POST0000005', 'USER0000005', 'TRIP0000006', 'Huế', 'Hành trình khám phá di sản Cố đô Huế trong 3 ngày 2 đêm', 'Lộ trình kết hợp Đại Nội, chùa Thiên Mụ và các lăng tẩm theo tuyến sông Hương kèm danh sách quán ăn ngon.', '["posts/POST0000005/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000006', 'USER0000006', 'TRIP0000007', 'Hà Nội', 'Bản đồ ẩm thực Phố cổ Hà Nội dành cho người mới đến lần đầu', 'Từ bát phở sáng sớm đến bún chả, cà phê trứng buổi chiều và đi dạo quanh Hồ Hoàn Kiếm.', '["posts/POST0000006/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000007', 'USER0000007', 'TRIP0000008', 'Hạ Long', 'Trải nghiệm ngủ đêm trên vịnh Hạ Long và chèo kayak hang Luồn', 'Kinh nghiệm chọn tàu tham quan vịnh phù hợp gia đình, lưu ý thời tiết và trang phục khi lên boong tàu.', '["posts/POST0000007/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000008', 'USER0000008', 'TRIP0000009', 'Sa Pa', 'Lịch trình Sa Pa 4 ngày: Săn mây đỉnh Fansipan và khám phá bản làng', 'Chi tiết cách di chuyển tàu hỏa Mường Hoa, vé cáp treo và món lẩu cá hồi ấm bụng mùa đông.', '["posts/POST0000008/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000009', 'USER0000009', 'TRIP0000010', 'Ninh Bình', 'Ninh Bình 2 ngày 1 đêm: Đi đò Tràng An và ngắm toàn cảnh Hang Múa', 'Hướng dẫn chọn tuyến đò Tràng An ít mệt nhất và thời điểm vàng chụp ảnh sen, lúa chín.', '["posts/POST0000009/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000010', 'USER0000010', 'TRIP0000011', 'TP. Hồ Chí Minh', 'Khám phá Sài Gòn trong 48 giờ từ kiến trúc Pháp cổ đến ẩm thực đêm', 'Kết hợp tham quan Dinh Độc Lập, Bưu điện Thành phố, cà phê chung cư và dạo bến Bạch Đằng.', '["posts/POST0000010/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000011', 'USER0000011', 'TRIP0000012', 'Đà Lạt', 'Đà Lạt tháng 1: Săn mây Cầu Đất, đồi thông và những quán lẩu nóng hổi', 'Chia sẻ hành trang giữ ấm cho đoàn có trẻ nhỏ và người lớn tuổi khi đi Đà Lạt mùa lạnh.', '["posts/POST0000011/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000012', 'USER0000012', 'TRIP0000013', 'Phú Quốc', 'Review 4 ngày nghỉ dưỡng Đảo Ngọc Phú Quốc và lặn ngắm san hô', 'So sánh các bãi biển Bắc đảo và Nam đảo, lịch trình đi cáp treo Hòn Thơm và ăn hải sản Hàm Ninh.', '["posts/POST0000012/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000013', 'USER0000013', 'TRIP0000014', 'Quy Nhơn', 'Quy Nhơn mùa nắng đẹp: Đường cong Eo Gió và biển xanh Kỳ Co', 'Kinh nghiệm ghép cano ra Kỳ Co giá tiết kiệm và thưởng thức bánh xèo tôm nhảy trứ danh.', '["posts/POST0000013/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000014', 'USER0000014', 'TRIP0000015', 'Cần Thơ', 'Một ngày lênh đênh chợ nổi Cái Răng và thưởng thức hủ tiếu ghe', 'Khởi hành từ bến Ninh Kiều lúc 05:30 sáng để cảm nhận nhịp sống sôi động trên sông nước miền Tây.', '["posts/POST0000014/cover.jpg"]'::jsonb, 1, 1, NULL),
    ('POST0000015', 'USER0000015', 'TRIP0000016', 'Vũng Tàu', 'Cuối tuần đổi gió 2 ngày ở Vũng Tàu từ TP.HCM chỉ hơn 2 giờ chạy xe', 'Lịch trình tắm biển Bãi Sau, leo ngọn Hải Đăng ngắm hoàng hôn và ăn bánh khọt nóng giòn.', '["posts/POST0000015/cover.jpg"]'::jsonb, 0, 1, NULL),
    ('POST0000016', 'USER0000016', 'TRIP0000017', 'Phan Thiết', 'Mũi Né – Bàu Trắng: Cung đường ven biển đẹp nhất Nam Trung Bộ', 'Kinh nghiệm thuê xe jeep ngắm bình minh trên đồi cát trắng và chụp ảnh bên xe nước vàng.', '["posts/POST0000016/cover.jpg"]'::jsonb, 0, 1, NULL),
    ('POST0000017', 'USER0000017', 'TRIP0000018', 'Côn Đảo', 'Hành trình về với Côn Đảo: Bình yên bãi Đầm Trầu và dấu ấn lịch sử', 'Thông tin giờ bay từ Cần Thơ/TP.HCM, thuê xe máy quanh đảo và ngắm máy bay hạ cánh sát bờ biển.', '["posts/POST0000017/cover.jpg"]'::jsonb, 0, 1, NULL),
    ('POST0000018', 'USER0000018', 'TRIP0000019', 'Cát Bà', 'Cát Bà 3 ngày 2 đêm: Trekking rừng quốc gia và chèo kayak vịnh Lan Hạ', 'Lịch trình cho nhóm bạn trẻ thích vận động, chinh phục đỉnh Ngự Lâm và cắm trại bên vịnh.', '["posts/POST0000018/cover.jpg"]'::jsonb, 0, 1, NULL),
    ('POST0000019', 'USER0000019', 'TRIP0000020', 'Hà Giang', 'Vòng cung Hà Giang 4 ngày: Mã Pí Lèng, hẻm Tu Sản và sông Nho Quế', 'Những điểm dừng nghỉ an toàn trên cung đường đèo, chuẩn bị bảo hộ và chọn thời điểm ít sương mù.', '["posts/POST0000019/cover.jpg"]'::jsonb, 0, 0, NULL),
    ('POST0000020', 'USER0000020', 'TRIP0000004', 'Đà Nẵng', 'Đà Nẵng 4 ngày: Biển Mỹ Khê, Ngũ Hành Sơn và bán đảo Sơn Trà', 'Gợi ý sắp xếp lịch trình hợp lý giữa khu vực trung tâm, Ngũ Hành Sơn và Sơn Trà để không mất sức.', '["posts/POST0000020/cover.jpg"]'::jsonb, 0, 0, NULL);

-- 16. 20 Blog Comments (CMT0000001..CMT0000020)
INSERT INTO blog_comments (id, post_id, user_id, content, upvote_count)
VALUES
    ('CMT0000001', 'POST0000001', 'USER0000001', 'Bài viết rất chi tiết, phần lưu ý đường một chiều ở Tam Đảo cực kỳ hữu ích!', 1),
    ('CMT0000002', 'POST0000001', 'USER0000003', 'Cuối tuần này mình sẽ sao chép lịch trình này đi thử luôn.', 1),
    ('CMT0000003', 'POST0000002', 'USER0000004', 'Quán Ngọc Trai ăn ngon thật, đi nhóm 4 người chia ra rất hợp lý.', 1),
    ('CMT0000004', 'POST0000002', 'USER0000005', 'Cảm ơn bạn đã review kỹ vụ đặt vé Hòn Mun từ sáng sớm.', 1),
    ('CMT0000005', 'POST0000003', 'USER0000006', 'Quán La May chụp ảnh buổi sáng 7h không dính bóng người luôn.', 0),
    ('CMT0000006', 'POST0000004', 'USER0000007', 'Hội An sáng sớm yên bình thật sự, uống ly cà phê ven sông rất thư giãn.', 0),
    ('CMT0000007', 'POST0000005', 'USER0000008', 'Lộ trình Đại Nội buổi sáng rồi chiều đi lăng rất hợp lý không bị nắng gắt.', 0),
    ('CMT0000008', 'POST0000006', 'USER0000009', 'Gợi ý thêm chè thập cẩm Hàng Bạc ăn buổi chiều cũng rất ngon nha.', 0),
    ('CMT0000009', 'POST0000007', 'USER0000010', 'Chèo kayak ở hang Luồn nước lặng nên người mới đi lần đầu cũng dễ chèo.', 0),
    ('CMT0000010', 'POST0000008', 'USER0000011', 'Tháng 12 lên Fansipan nhớ mang thêm miếng dán giữ nhiệt nhé mọi người.', 0),
    ('CMT0000011', 'POST0000009', 'USER0000012', 'Tuyến 2 Tràng An phong cảnh quá đẹp, ngồi đò khoảng 2 tiếng rưỡi vừa khít.', 0),
    ('CMT0000012', 'POST0000010', 'USER0000013', 'Bến Bạch Đằng buổi tối gió mát và ngắm thành phố lên đèn rất đẹp.', 0),
    ('CMT0000013', 'POST0000011', 'USER0000014', 'Đồi chè Cầu Đất sáng sớm hơi lạnh nhưng lúc nắng lên nhìn mê luôn.', 0),
    ('CMT0000014', 'POST0000012', 'USER0000015', 'Đi cáp treo Hòn Thơm vào ngày nắng nước biển nhìn trong như ngọc.', 0),
    ('CMT0000015', 'POST0000013', 'USER0000016', 'Bánh xèo tôm nhảy ở Quy Nhơn ăn nóng giòn rụm, nhất định phải thử.', 0),
    ('CMT0000016', 'POST0000014', 'USER0000017', 'Đi chợ nổi nên đi từ 5h30 sáng mới kịp lúc ghe thuyền tấp nập nhất.', 0),
    ('CMT0000017', 'POST0000015', 'USER0000018', 'Vũng Tàu đi 2 ngày cuối tuần nạp năng lượng quá ổn áp.', 0),
    ('CMT0000018', 'POST0000016', 'USER0000019', 'Bàu Trắng sáng sớm chụp ảnh đồi cát không bị nắng chói.', 0),
    ('CMT0000019', 'POST0000017', 'USER0000020', 'Bãi Đầm Trầu ngay cạnh sân bay Côn Đảo xem máy bay hạ cánh siêu gần.', 0),
    ('CMT0000020', 'POST0000018', 'USER0000002', 'Đỉnh Ngự Lâm nhìn ra toàn cảnh rừng Cát Bà rất đã mắt.', 0);

-- 17. 20 Blog Upvotes (UPV0000001..UPV0000020: 16 post upvotes + 4 comment upvotes matching counts above)
INSERT INTO blog_upvotes (id, user_id, post_id, comment_id)
VALUES
    ('UPV0000001', 'USER0000001', 'POST0000001', NULL),
    ('UPV0000002', 'USER0000003', 'POST0000001', NULL),
    ('UPV0000003', 'USER0000001', 'POST0000002', NULL),
    ('UPV0000004', 'USER0000004', 'POST0000002', NULL),
    ('UPV0000005', 'USER0000002', 'POST0000003', NULL),
    ('UPV0000006', 'USER0000003', 'POST0000004', NULL),
    ('UPV0000007', 'USER0000006', 'POST0000005', NULL),
    ('UPV0000008', 'USER0000007', 'POST0000006', NULL),
    ('UPV0000009', 'USER0000008', 'POST0000007', NULL),
    ('UPV0000010', 'USER0000009', 'POST0000008', NULL),
    ('UPV0000011', 'USER0000010', 'POST0000009', NULL),
    ('UPV0000012', 'USER0000011', 'POST0000010', NULL),
    ('UPV0000013', 'USER0000012', 'POST0000011', NULL),
    ('UPV0000014', 'USER0000013', 'POST0000012', NULL),
    ('UPV0000015', 'USER0000014', 'POST0000013', NULL),
    ('UPV0000016', 'USER0000015', 'POST0000014', NULL),
    ('UPV0000017', 'USER0000002', NULL, 'CMT0000001'),
    ('UPV0000018', 'USER0000004', NULL, 'CMT0000002'),
    ('UPV0000019', 'USER0000005', NULL, 'CMT0000003'),
    ('UPV0000020', 'USER0000006', NULL, 'CMT0000004');

-- Synchronize all 18 sequences so newly created records start at ...0000021
SELECT setval('seq_destinations', 20, true);
SELECT setval('seq_users', 20, true);
SELECT setval('seq_places', 20, true);
SELECT setval('seq_trips', 20, true);
SELECT setval('seq_user_places', 20, true);
SELECT setval('seq_itinerary_days', 20, true);
SELECT setval('seq_activities', 20, true);
SELECT setval('seq_activity_alternatives', 20, true);
SELECT setval('seq_expenses', 20, true);
SELECT setval('seq_trip_checklist_items', 20, true);
SELECT setval('seq_conversations', 20, true);
SELECT setval('seq_messages', 20, true);
SELECT setval('seq_ai_tool_executions', 20, true);
SELECT setval('seq_ai_proposals', 20, true);
SELECT setval('seq_destination_knowledge', 20, true);
SELECT setval('seq_blog_posts', 20, true);
SELECT setval('seq_blog_comments', 20, true);
SELECT setval('seq_blog_upvotes', 20, true);

COMMIT;
