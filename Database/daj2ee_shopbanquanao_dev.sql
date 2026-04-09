-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1
-- Thời gian đã tạo: Th4 09, 2026 lúc 07:59 AM
-- Phiên bản máy phục vụ: 10.4.32-MariaDB
-- Phiên bản PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Cơ sở dữ liệu: `daj2ee_shopbanquanao_dev`
--

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `category`
--

CREATE TABLE `category` (
  `id` bigint(20) NOT NULL,
  `name` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `category`
--

INSERT INTO `category` (`id`, `name`) VALUES
(1, 'váy'),
(2, 'đầm body'),
(3, 'quần jean'),
(4, 'áo khoác'),
(5, 'áo khoác nam');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `loyalty_transactions`
--

CREATE TABLE `loyalty_transactions` (
  `id` bigint(20) NOT NULL,
  `amount` double NOT NULL,
  `balance_after` int(11) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `points_delta` int(11) NOT NULL,
  `type` enum('ORDER_EARN','ORDER_REDEEM','ORDER_REFUND','VOUCHER_REDEEM') NOT NULL,
  `order_id` bigint(20) DEFAULT NULL,
  `user_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `loyalty_transactions`
--

INSERT INTO `loyalty_transactions` (`id`, `amount`, `balance_after`, `created_at`, `description`, `points_delta`, `type`, `order_id`, `user_id`) VALUES
(1, 509150, 50, '2026-04-08 22:58:58.000000', 'Cong diem don #4', 50, 'ORDER_EARN', 4, 7);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `orders`
--

CREATE TABLE `orders` (
  `id` bigint(20) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `customer_name` varchar(255) DEFAULT NULL,
  `loyalty_discount_amount` double NOT NULL DEFAULT 0,
  `loyalty_points_earned` int(11) NOT NULL DEFAULT 0,
  `loyalty_points_used` int(11) NOT NULL DEFAULT 0,
  `loyalty_refunded` bit(1) NOT NULL DEFAULT b'0',
  `payment_method` varchar(255) DEFAULT NULL,
  `paypal_order_id` varchar(100) DEFAULT NULL,
  `phone` varchar(255) DEFAULT NULL,
  `status` varchar(50) DEFAULT NULL,
  `total` double NOT NULL,
  `voucher_code` varchar(255) DEFAULT NULL,
  `user_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `orders`
--

INSERT INTO `orders` (`id`, `address`, `created_at`, `customer_name`, `loyalty_discount_amount`, `loyalty_points_earned`, `loyalty_points_used`, `loyalty_refunded`, `payment_method`, `paypal_order_id`, `phone`, `status`, `total`, `voucher_code`, `user_id`) VALUES
(1, 'rr', '2026-04-08 20:50:56.000000', 'admin', 0, 0, 0, b'0', 'PAYPAL', '8PD06810K5977142G', '0123456789', 'PENDING', 799000, NULL, 1),
(2, 'ttt', '2026-04-08 21:24:56.000000', '3735_Lê Văn Vũ', 0, 0, 0, b'0', 'PAYPAL', '21577181K7233644T', '093893336666', 'PENDING', 599000, NULL, 7),
(3, 'hgh', '2026-04-08 21:35:25.000000', '3735_Lê Văn Vũ', 0, 0, 0, b'0', 'PAYPAL', '7WY3136138688660X', '093893336666', 'PENDING', 1999000, NULL, 7),
(4, 'ttt', '2026-04-08 21:48:45.000000', '3735_Lê Văn Vũ', 0, 50, 0, b'0', 'PAYPAL', '8YN446853A904050F', '093893336666', 'COMPLETED', 509150, 'CMSALE15', 7),
(5, '123', '2026-04-08 22:28:24.000000', '3735_Lê Văn Vũ', 0, 0, 0, b'0', 'PAYPAL', '1BA52972CD2389601', '093893336666', 'SHIPPING', 599000, NULL, 7),
(6, 'ttt', '2026-04-08 23:42:33.000000', '3735_Lê Văn Vũ', 0, 0, 0, b'0', 'PAYPAL', '3C58176752301013S', '093893336666', 'PROCESSING', 1999000, NULL, 7);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `order_details`
--

CREATE TABLE `order_details` (
  `id` bigint(20) NOT NULL,
  `price` double NOT NULL,
  `quantity` int(11) NOT NULL,
  `size` varchar(255) DEFAULT NULL,
  `order_id` bigint(20) DEFAULT NULL,
  `product_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `order_details`
--

INSERT INTO `order_details` (`id`, `price`, `quantity`, `size`, `order_id`, `product_id`) VALUES
(1, 799000, 1, 'M', 1, 2),
(2, 599000, 1, 'M', 2, 4),
(3, 1999000, 1, 'L', 3, 3),
(4, 599000, 1, 'L', 4, 4),
(5, 599000, 1, 'L', 5, 4),
(6, 1999000, 1, 'L', 6, 3);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `payment_audit_logs`
--

CREATE TABLE `payment_audit_logs` (
  `id` bigint(20) NOT NULL,
  `capture_status` varchar(60) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `event_type` varchar(50) NOT NULL,
  `message` varchar(1000) DEFAULT NULL,
  `paypal_order_id` varchar(100) DEFAULT NULL,
  `paypal_token` varchar(255) DEFAULT NULL,
  `provider` varchar(30) NOT NULL,
  `order_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `payment_audit_logs`
--

INSERT INTO `payment_audit_logs` (`id`, `capture_status`, `created_at`, `event_type`, `message`, `paypal_order_id`, `paypal_token`, `provider`, `order_id`) VALUES
(1, 'CREATED', '2026-04-08 20:50:58.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '8PD06810K5977142G', NULL, 'PAYPAL', 1),
(2, 'CREATED', '2026-04-08 21:24:57.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '21577181K7233644T', NULL, 'PAYPAL', 2),
(3, 'CREATED', '2026-04-08 21:35:27.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '7WY3136138688660X', NULL, 'PAYPAL', 3),
(4, 'CREATED', '2026-04-08 21:48:46.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '8YN446853A904050F', NULL, 'PAYPAL', 4),
(5, 'CREATED', '2026-04-08 22:28:26.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '1BA52972CD2389601', NULL, 'PAYPAL', 5),
(6, 'CAPTURED', '2026-04-08 22:28:54.000000', 'CAPTURE', 'Capture PayPal thanh cong.', '1BA52972CD2389601', '1BA52972CD2389601', 'PAYPAL', 5),
(7, 'CREATED', '2026-04-08 23:42:36.000000', 'CREATE', 'Tao don PayPal thanh cong, cho nguoi dung phe duyet.', '3C58176752301013S', NULL, 'PAYPAL', 6),
(8, 'CAPTURED', '2026-04-08 23:43:25.000000', 'CAPTURE', 'Capture PayPal thanh cong.', '3C58176752301013S', '3C58176752301013S', 'PAYPAL', 6);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `product`
--

CREATE TABLE `product` (
  `id` bigint(20) NOT NULL,
  `average_rating` double NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `image` varchar(255) DEFAULT NULL,
  `name` varchar(255) DEFAULT NULL,
  `price` double NOT NULL,
  `quantity` int(11) NOT NULL,
  `review_count` int(11) NOT NULL,
  `sold_count` int(11) NOT NULL,
  `category_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `product`
--

INSERT INTO `product` (`id`, `average_rating`, `description`, `image`, `name`, `price`, `quantity`, `review_count`, `sold_count`, `category_id`) VALUES
(1, 0, 'váy xinh cute', 'dbf0cef3-997a-4452-92d0-13ef1aa342fc.webp', 'váy nữ siêu xinh', 500000, 15, 0, 0, 1),
(2, 0, 'quần trend siêu hot', '4bec7c7b-bb15-4888-89fb-6f66adc04c6f.webp', 'quần jean nam nữ', 799000, 98, 0, 0, 3),
(3, 5, 'xinh dễ mặc phối dễ', '95685427-9f08-435c-8d1b-ba7559d0bbf6.webp', 'set đầm body ', 1999000, 8, 1, 0, 2),
(4, 4, 'áo xịn dễ phối nam', '6babc85b-2ad5-41f2-ac76-7ff5cb2f9e07.webp', 'áo jacket nam', 599000, 8, 1, 1, 5);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `product_images`
--

CREATE TABLE `product_images` (
  `id` bigint(20) NOT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `product_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `product_images`
--

INSERT INTO `product_images` (`id`, `image_url`, `product_id`) VALUES
(1, 'b7d375e2-3280-4d12-b241-32ce5b9b7df1.webp', 1),
(2, 'fb8826b9-414d-49a5-90e8-476a4a25080b.webp', 1),
(3, 'eff4742f-87c6-471c-8e54-70829b5c825d.webp', 1),
(4, '758cf4ec-b40b-4938-a867-fe2bad5d56b3.webp', 2),
(5, '22310988-5d0c-42e4-8d3f-ff6576dce6aa.webp', 2),
(6, 'd1bebed6-d99d-44cb-8ba5-bdb99ae37383.webp', 2),
(7, 'fb423c1e-11c2-419b-8fde-b54dba8250d9.webp', 2),
(8, '94ebdd32-0624-46ef-aa24-7809e173c60e.webp', 3),
(9, '3301073b-44a4-4ef7-bc60-e3a1b3da382b.webp', 3),
(10, '6954e66d-b338-4491-a587-5b6317d18c0b.webp', 3),
(11, '15c469a9-0719-42eb-a36f-e2a537d79161.webp', 3),
(12, '9982cf2b-daef-4d18-8532-072942cca1ef.webp', 4),
(13, '199860d1-00d6-482d-9598-36c4078dc63a.webp', 4),
(14, 'b7768806-0a48-480c-bf99-89c66a0b1974.webp', 4),
(15, 'fabe5ca9-23a1-47aa-9fe0-8e67ac79f91c.webp', 4);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `reviews`
--

CREATE TABLE `reviews` (
  `id` bigint(20) NOT NULL,
  `comment` text DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `rating` int(11) NOT NULL,
  `status` enum('APPROVED','HIDDEN','PENDING') NOT NULL,
  `product_id` bigint(20) DEFAULT NULL,
  `user_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `reviews`
--

INSERT INTO `reviews` (`id`, `comment`, `created_at`, `rating`, `status`, `product_id`, `user_id`) VALUES
(1, 'helo', '2026-04-08 23:45:42.000000', 5, 'APPROVED', 3, 7),
(2, 'vu', '2026-04-08 23:46:15.000000', 4, 'APPROVED', 4, 7);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `roles`
--

CREATE TABLE `roles` (
  `id` bigint(20) NOT NULL,
  `name` varchar(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `roles`
--

INSERT INTO `roles` (`id`, `name`) VALUES
(2, 'ADMIN'),
(1, 'USER');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users`
--

CREATE TABLE `users` (
  `id` bigint(20) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `enabled` bit(1) NOT NULL,
  `full_name` varchar(255) DEFAULT NULL,
  `loyalty_lifetime_points` int(11) NOT NULL,
  `loyalty_points` int(11) NOT NULL,
  `member_tier` enum('BRONZE','GOLD','PLATINUM','SILVER') NOT NULL,
  `password` varchar(255) NOT NULL,
  `phone` varchar(15) DEFAULT NULL,
  `reset_token` varchar(255) DEFAULT NULL,
  `username` varchar(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `users`
--

INSERT INTO `users` (`id`, `address`, `avatar`, `email`, `enabled`, `full_name`, `loyalty_lifetime_points`, `loyalty_points`, `member_tier`, `password`, `phone`, `reset_token`, `username`) VALUES
(1, '', '40c3639f-1e74-4b1f-8407-bf1e24c12faf.jpg', 'admin@example.com', b'1', '', 0, 0, 'BRONZE', '$2a$10$Vv5AafzQ95G2BDBCAvWAougkq1GtC09mQnhFE3H5ym.HABFJ3JIuy', '0123456789', NULL, 'admin'),
(2, NULL, NULL, 'admin_backup@example.com', b'1', NULL, 0, 0, 'BRONZE', '$2a$10$1G9t4v3FerFMxNrI2tqPL.n4IDgv4sbGZE3I1QPcxmICjTeEhNDD.', '0000000000', NULL, 'admin_backup'),
(3, NULL, NULL, 'admin2@example.com', b'1', NULL, 0, 0, 'BRONZE', '$2a$10$cVK2wJ0Buc/L0MJZz41tC.NDhkeJhic9c2xj5svrWpqnFvyk7FUG6', '0987654322', NULL, 'admin2'),
(4, NULL, NULL, 'user@example.com', b'1', NULL, 0, 0, 'BRONZE', '$2a$10$A7UweyesXtmMxcAu6xS4I.NIMueTsbheej/0quSGDoq6A1c3YdUw2', '0987654321', NULL, 'user'),
(5, NULL, NULL, 'manager@example.com', b'1', NULL, 0, 0, 'BRONZE', '$2a$10$le3L3minN/3d03p2qI8pM.x0folqGCgOeYZ0SCylOiq1KnlbaOb56', NULL, NULL, 'manager'),
(6, NULL, NULL, 'vu@gmail.com', b'1', NULL, 0, 0, 'BRONZE', '$2a$10$7IvmtcwtGdxCciU/552JWupOVPWG2cpTKYxX2NkE/US.LaH3jeBka', '093893336666', NULL, 'Văn Vũ'),
(7, NULL, NULL, 'levanvu11012004@gmail.com', b'1', '3735_Lê Văn Vũ', 50, 50, 'BRONZE', '$2a$10$.KGk.IUCQMoqpQeB2oBRKuPQP5a25sIM/anMaUNIecfrF30RE6c46', NULL, NULL, 'levanvu11012004');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users_favorites`
--

CREATE TABLE `users_favorites` (
  `user_id` bigint(20) NOT NULL,
  `product_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `users_favorites`
--

INSERT INTO `users_favorites` (`user_id`, `product_id`) VALUES
(7, 1),
(7, 4);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users_roles`
--

CREATE TABLE `users_roles` (
  `user_id` bigint(20) NOT NULL,
  `role_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `users_roles`
--

INSERT INTO `users_roles` (`user_id`, `role_id`) VALUES
(1, 1),
(1, 2),
(2, 1),
(2, 2),
(3, 1),
(3, 2),
(4, 1),
(5, 2),
(6, 1),
(7, 1);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `user_addresses`
--

CREATE TABLE `user_addresses` (
  `id` bigint(20) NOT NULL,
  `address_line` varchar(500) NOT NULL,
  `is_default` bit(1) NOT NULL,
  `phone` varchar(20) NOT NULL,
  `recipient_name` varchar(255) NOT NULL,
  `user_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `voucher`
--

CREATE TABLE `voucher` (
  `id` bigint(20) NOT NULL,
  `code` varchar(255) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `discount_type` varchar(255) DEFAULT NULL,
  `discount_value` double NOT NULL,
  `expiration_date` date DEFAULT NULL,
  `loyalty_points_cost` int(11) NOT NULL,
  `loyalty_voucher` bit(1) NOT NULL,
  `min_order_amount` double NOT NULL,
  `owner_username` varchar(255) DEFAULT NULL,
  `per_user_limit` int(11) NOT NULL,
  `usage_limit` int(11) NOT NULL,
  `used_count` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Đang đổ dữ liệu cho bảng `voucher`
--

INSERT INTO `voucher` (`id`, `code`, `description`, `discount_type`, `discount_value`, `expiration_date`, `loyalty_points_cost`, `loyalty_voucher`, `min_order_amount`, `owner_username`, `per_user_limit`, `usage_limit`, `used_count`) VALUES
(1, 'CMSALE15', 'Giam 15% cho don tu 100k', 'PERCENTAGE', 15, '2027-04-08', 0, b'0', 100000, NULL, 2, 200, 1),
(2, 'COOLNEW30K', 'Giam 30k cho don tu 149k', 'AMOUNT', 30000, '2026-04-15', 0, b'0', 149000, NULL, 1, 120, 0),
(3, 'FREESHIP', 'Mien phi van chuyen toi da 30k', 'AMOUNT', 30000, '2026-05-08', 0, b'0', 0, NULL, 3, 500, 0),
(4, 'VANVUSALE200K', 'tối đa 200k', 'AMOUNT', 200000, '2026-04-30', 0, b'0', 2000000, NULL, 1, 15, 0),
(5, 'KMLEVANVU', 'Giảm 30k cho đơn từ 149k', 'PERCENTAGE', 50, '2026-04-30', 0, b'0', 2500000, NULL, 1, 10, 0);

--
-- Chỉ mục cho các bảng đã đổ
--

--
-- Chỉ mục cho bảng `category`
--
ALTER TABLE `category`
  ADD PRIMARY KEY (`id`);

--
-- Chỉ mục cho bảng `loyalty_transactions`
--
ALTER TABLE `loyalty_transactions`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK52ee4932gargabsnvpqv9roio` (`order_id`),
  ADD KEY `FK6abe0rsidtoc0x44b02rwyl34` (`user_id`);

--
-- Chỉ mục cho bảng `orders`
--
ALTER TABLE `orders`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK32ql8ubntj5uh44ph9659tiih` (`user_id`);

--
-- Chỉ mục cho bảng `order_details`
--
ALTER TABLE `order_details`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKjyu2qbqt8gnvno9oe9j2s2ldk` (`order_id`),
  ADD KEY `FKinivj2k1370kw224lavkm3rqm` (`product_id`);

--
-- Chỉ mục cho bảng `payment_audit_logs`
--
ALTER TABLE `payment_audit_logs`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKandh4wps0huiqg6s9gasr2im0` (`order_id`);

--
-- Chỉ mục cho bảng `product`
--
ALTER TABLE `product`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK1mtsbur82frn64de7balymq9s` (`category_id`);

--
-- Chỉ mục cho bảng `product_images`
--
ALTER TABLE `product_images`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKi8jnqq05sk5nkma3pfp3ylqrt` (`product_id`);

--
-- Chỉ mục cho bảng `reviews`
--
ALTER TABLE `reviews`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK9yqmlf28ges8c30nj4v4hva7t` (`product_id`),
  ADD KEY `FKcgy7qjc1r99dp117y9en6lxye` (`user_id`);

--
-- Chỉ mục cho bảng `roles`
--
ALTER TABLE `roles`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`);

--
-- Chỉ mục cho bảng `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`),
  ADD UNIQUE KEY `UKr43af9ap4edm43mmtq01oddj6` (`username`);

--
-- Chỉ mục cho bảng `users_favorites`
--
ALTER TABLE `users_favorites`
  ADD PRIMARY KEY (`user_id`,`product_id`),
  ADD KEY `FKkhgfnnobnuijg4c23epylx1i2` (`product_id`);

--
-- Chỉ mục cho bảng `users_roles`
--
ALTER TABLE `users_roles`
  ADD PRIMARY KEY (`user_id`,`role_id`),
  ADD KEY `FKj6m8fwv7oqv74fcehir1a9ffy` (`role_id`);

--
-- Chỉ mục cho bảng `user_addresses`
--
ALTER TABLE `user_addresses`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKn2fisxyyu3l9wlch3ve2nocgp` (`user_id`);

--
-- Chỉ mục cho bảng `voucher`
--
ALTER TABLE `voucher`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKpvh1lqheshnjoekevvwla03xn` (`code`);

--
-- AUTO_INCREMENT cho các bảng đã đổ
--

--
-- AUTO_INCREMENT cho bảng `category`
--
ALTER TABLE `category`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT cho bảng `loyalty_transactions`
--
ALTER TABLE `loyalty_transactions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT cho bảng `orders`
--
ALTER TABLE `orders`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT cho bảng `order_details`
--
ALTER TABLE `order_details`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT cho bảng `payment_audit_logs`
--
ALTER TABLE `payment_audit_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT cho bảng `product`
--
ALTER TABLE `product`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT cho bảng `product_images`
--
ALTER TABLE `product_images`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=16;

--
-- AUTO_INCREMENT cho bảng `reviews`
--
ALTER TABLE `reviews`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT cho bảng `roles`
--
ALTER TABLE `roles`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT cho bảng `users`
--
ALTER TABLE `users`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT cho bảng `user_addresses`
--
ALTER TABLE `user_addresses`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT cho bảng `voucher`
--
ALTER TABLE `voucher`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- Các ràng buộc cho các bảng đã đổ
--

--
-- Các ràng buộc cho bảng `loyalty_transactions`
--
ALTER TABLE `loyalty_transactions`
  ADD CONSTRAINT `FK52ee4932gargabsnvpqv9roio` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  ADD CONSTRAINT `FK6abe0rsidtoc0x44b02rwyl34` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- Các ràng buộc cho bảng `orders`
--
ALTER TABLE `orders`
  ADD CONSTRAINT `FK32ql8ubntj5uh44ph9659tiih` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- Các ràng buộc cho bảng `order_details`
--
ALTER TABLE `order_details`
  ADD CONSTRAINT `FKinivj2k1370kw224lavkm3rqm` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`),
  ADD CONSTRAINT `FKjyu2qbqt8gnvno9oe9j2s2ldk` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`);

--
-- Các ràng buộc cho bảng `payment_audit_logs`
--
ALTER TABLE `payment_audit_logs`
  ADD CONSTRAINT `FKandh4wps0huiqg6s9gasr2im0` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`);

--
-- Các ràng buộc cho bảng `product`
--
ALTER TABLE `product`
  ADD CONSTRAINT `FK1mtsbur82frn64de7balymq9s` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`);

--
-- Các ràng buộc cho bảng `product_images`
--
ALTER TABLE `product_images`
  ADD CONSTRAINT `FKi8jnqq05sk5nkma3pfp3ylqrt` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`);

--
-- Các ràng buộc cho bảng `reviews`
--
ALTER TABLE `reviews`
  ADD CONSTRAINT `FK9yqmlf28ges8c30nj4v4hva7t` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`),
  ADD CONSTRAINT `FKcgy7qjc1r99dp117y9en6lxye` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- Các ràng buộc cho bảng `users_favorites`
--
ALTER TABLE `users_favorites`
  ADD CONSTRAINT `FKjkspbcfcy7pqc88p789pg50jm` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `FKkhgfnnobnuijg4c23epylx1i2` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`);

--
-- Các ràng buộc cho bảng `users_roles`
--
ALTER TABLE `users_roles`
  ADD CONSTRAINT `FK2o0jvgh89lemvvo17cbqvdxaa` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `FKj6m8fwv7oqv74fcehir1a9ffy` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`);

--
-- Các ràng buộc cho bảng `user_addresses`
--
ALTER TABLE `user_addresses`
  ADD CONSTRAINT `FKn2fisxyyu3l9wlch3ve2nocgp` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
