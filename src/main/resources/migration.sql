-- CoWorkHub · migration.sql
-- Esquema completo (el mismo que genera Hibernate a partir de las entidades) y datos de prueba.
-- Uso: mysql -u coworkhub -p < src/main/resources/migration.sql
-- Las fechas de las reservas se calculan desde el día en que se ejecuta, igual que en import.sql.

CREATE DATABASE IF NOT EXISTS coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE coworkhub;

-- Las fechas de prueba usan NOW() y CURDATE(): se calculan en la zona horaria de la sesión.
-- Los servidores MySQL (y la imagen de Docker) suelen estar en UTC; se fija la hora de Colombia,
-- que es la que usa el backend. Cámbiela si el backend corre en otra zona.
SET time_zone = '-05:00';

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `additional_services`;
DROP TABLE IF EXISTS `booking_items`;
DROP TABLE IF EXISTS `bookings`;
DROP TABLE IF EXISTS `equipment`;
DROP TABLE IF EXISTS `locations`;
DROP TABLE IF EXISTS `members`;
DROP TABLE IF EXISTS `membership_plans`;
DROP TABLE IF EXISTS `room_equipment`;
DROP TABLE IF EXISTS `rooms`;
DROP TABLE IF EXISTS `user_accounts`;

-- Esquema
CREATE TABLE `additional_services` (
  `unit_price` decimal(10,2) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKf7cdh07s4bs1qavhcdtiftbv4` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `booking_items` (
  `applied_unit_price` decimal(10,2) NOT NULL,
  `quantity` int NOT NULL,
  `booking_id` bigint NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `service_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_booking_items_booking_service` (`booking_id`,`service_id`),
  KEY `FKq2m1rsv5kb7464rmpliamu490` (`service_id`),
  CONSTRAINT `FKq2m1rsv5kb7464rmpliamu490` FOREIGN KEY (`service_id`) REFERENCES `additional_services` (`id`),
  CONSTRAINT `FKrw74irmyat5c39cnjkn02u99m` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `bookings` (
  `attendees` int NOT NULL,
  `cancellation_fee` decimal(12,2) NOT NULL,
  `hours_returned` bit(1) NOT NULL,
  `included_hours` decimal(6,2) NOT NULL,
  `room_cost` decimal(12,2) NOT NULL,
  `services_cost` decimal(12,2) NOT NULL,
  `total_cost` decimal(12,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `end_time` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `member_id` bigint NOT NULL,
  `room_id` bigint NOT NULL,
  `start_time` datetime(6) NOT NULL,
  `status` enum('CANCELLED','COMPLETED','CONFIRMED','PENDING') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_bookings_room_time` (`room_id`,`start_time`,`end_time`),
  KEY `idx_bookings_member_time` (`member_id`,`start_time`),
  CONSTRAINT `FK2hu43b2w26um1gql30wbf0173` FOREIGN KEY (`member_id`) REFERENCES `members` (`id`),
  CONSTRAINT `FKrgoycol97o21kpjodw1qox4nc` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `equipment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKm6whtgwe6ya84f59coio1j1wh` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `locations` (
  `closing_time` time NOT NULL,
  `opening_time` time NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `city` varchar(80) NOT NULL,
  `name` varchar(100) NOT NULL,
  `address` varchar(150) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `members` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `plan_id` bigint NOT NULL,
  `user_account_id` bigint DEFAULT NULL,
  `document_number` varchar(20) NOT NULL,
  `email` varchar(120) NOT NULL,
  `full_name` varchar(120) NOT NULL,
  `status` enum('ACTIVE','SUSPENDED') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKd5c97lgxv17hn0p5c4ttbxxqk` (`document_number`),
  UNIQUE KEY `UK9d30a9u1qpg8eou0otgkwrp5d` (`email`),
  UNIQUE KEY `UK3v63j60dtktxj4q0darlbppg1` (`user_account_id`),
  KEY `FKjuwy40aicmdogitnkjj38s78k` (`plan_id`),
  CONSTRAINT `FKdkq38de7wa91vr0tkssv9m8d2` FOREIGN KEY (`user_account_id`) REFERENCES `user_accounts` (`id`),
  CONSTRAINT `FKjuwy40aicmdogitnkjj38s78k` FOREIGN KEY (`plan_id`) REFERENCES `membership_plans` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `membership_plans` (
  `included_hours_per_month` int NOT NULL,
  `max_active_bookings` int NOT NULL,
  `overage_discount` decimal(5,2) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnconflq2x1uvxvs7sc0mnmh4` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `room_equipment` (
  `equipment_id` bigint NOT NULL,
  `room_id` bigint NOT NULL,
  PRIMARY KEY (`equipment_id`,`room_id`),
  KEY `FKiyhaivc7it7c8go6ursatnvte` (`room_id`),
  CONSTRAINT `FKiyhaivc7it7c8go6ursatnvte` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`id`),
  CONSTRAINT `FKrmdm2ihfq0rjieivqjmnty6hq` FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `rooms` (
  `active` bit(1) NOT NULL,
  `capacity` int NOT NULL,
  `hourly_rate` decimal(10,2) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `location_id` bigint NOT NULL,
  `name` varchar(100) NOT NULL,
  `type` enum('DESK','MEETING_ROOM','PRIVATE_OFFICE') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rooms_location_name` (`location_id`,`name`),
  CONSTRAINT `FKn44nnd0bt5f0gwkdtw5ub1esg` FOREIGN KEY (`location_id`) REFERENCES `locations` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `user_accounts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `role` enum('ADMIN','MEMBER','RECEPTIONIST') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKlxwlgwuy2yrbye2vgs9w9x7mr` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
SET FOREIGN_KEY_CHECKS = 1;

-- Datos de prueba (copia de import.sql)
-- =====================================================================
-- CoWorkHub - Datos de prueba
-- Hibernate ejecuta este archivo al arrancar, justo después de crear las tablas
-- (spring.jpa.hibernate.ddl-auto=create). Cada sentencia va en una sola línea.
-- Las fechas de las reservas se calculan a partir de hoy para que las futuras sigan siendo futuras.
-- Contraseñas (BCrypt): admin/admin123, recepcion/recepcion123, ana/ana123, carlos/carlos123
-- =====================================================================

-- Sedes
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (1, 'CoWorkHub Centro', 'Bogotá', 'Carrera 7 # 32-16', '07:00:00', '20:00:00');
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (2, 'CoWorkHub Poblado', 'Medellín', 'Calle 10 # 43D-25', '08:00:00', '18:00:00');

-- Equipamiento
INSERT INTO equipment (id, name) VALUES (1, 'Proyector');
INSERT INTO equipment (id, name) VALUES (2, 'Pizarra');
INSERT INTO equipment (id, name) VALUES (3, 'Videoconferencia');
INSERT INTO equipment (id, name) VALUES (4, 'Televisor');
INSERT INTO equipment (id, name) VALUES (5, 'Aire acondicionado');

-- Salas (la 6 está inactiva)
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (1, 'Sala Andes', 'MEETING_ROOM', 10, 40000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (2, 'Oficina Caribe', 'PRIVATE_OFFICE', 4, 30000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (3, 'Escritorio Flex 1', 'DESK', 1, 10000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (4, 'Sala Pacífico', 'MEETING_ROOM', 8, 35000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (5, 'Oficina Llanos', 'PRIVATE_OFFICE', 3, 28000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (6, 'Sala Amazonas', 'MEETING_ROOM', 12, 45000.00, false, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (7, 'Escritorio Flex 2', 'DESK', 1, 12000.00, true, 2);

-- Equipamiento de cada sala
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (2, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (2, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (3, 5);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (5, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (5, 5);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (6, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (6, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (7, 5);

-- Servicios adicionales
INSERT INTO additional_services (id, name, unit_price) VALUES (1, 'Café y agua', 5000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (2, 'Impresiones', 500.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (3, 'Almuerzo ejecutivo', 18000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (4, 'Parqueadero', 8000.00);

-- Planes de membresía (overage_discount en porcentaje)
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (1, 'Pago por uso', 0, 0.00, 4);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (2, 'Básico', 10, 5.00, 2);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (3, 'Profesional', 30, 10.00, 4);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (4, 'Empresarial', 80, 20.00, 8);

-- Cuentas de usuario (los empleados no tienen miembro asociado)
INSERT INTO user_accounts (id, username, password, role) VALUES (1, 'admin', '$2a$10$XqymihhJ/J7dvHN1EtqmluoBdY9waG.ASMdp4T0O7R2tcFX0DgVtS', 'ADMIN');
INSERT INTO user_accounts (id, username, password, role) VALUES (2, 'recepcion', '$2a$10$ua/Ml7LzUczCWL.qiThXFunMJpU4aMqNXCqHFbJbWtoxpKp6K9Isq', 'RECEPTIONIST');
INSERT INTO user_accounts (id, username, password, role) VALUES (3, 'ana', '$2a$10$iTrHUF51YBfOp28Ap6R7M.8Xc6OjQGQkR5rkaG2M/hSiD6adKt2vW', 'MEMBER');
INSERT INTO user_accounts (id, username, password, role) VALUES (4, 'carlos', '$2a$10$BM2PdgKe1eG89jjazTy/nezABDYPLdVuQJ7siBg9DwOUToDGcPCPK', 'MEMBER');

-- Miembros (Laura, Jorge y Sofía no tienen cuenta; Jorge está suspendido)
INSERT INTO members (id, document_number, full_name, email, status, plan_id, user_account_id) VALUES (1, '1012345678', 'Ana Gómez', 'ana.gomez@correo.com', 'ACTIVE', 2, 3);
INSERT INTO members (id, document_number, full_name, email, status, plan_id, user_account_id) VALUES (2, '1023456789', 'Carlos Pérez', 'carlos.perez@correo.com', 'ACTIVE', 3, 4);
INSERT INTO members (id, document_number, full_name, email, status, plan_id, user_account_id) VALUES (3, '1034567890', 'Laura Martínez', 'laura.martinez@correo.com', 'ACTIVE', 4, NULL);
INSERT INTO members (id, document_number, full_name, email, status, plan_id, user_account_id) VALUES (4, '1045678901', 'Jorge Ramírez', 'jorge.ramirez@correo.com', 'SUSPENDED', 2, NULL);
INSERT INTO members (id, document_number, full_name, email, status, plan_id, user_account_id) VALUES (5, '1056789012', 'Sofía Torres', 'sofia.torres@correo.com', 'ACTIVE', 1, NULL);

-- Reservas pasadas
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (1, TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '11:00:00'), 6, 'COMPLETED', 0.00, 30000.00, 30000.00, 0.00, 2.00, false, NOW() - INTERVAL 10 DAY, 1, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (2, TIMESTAMP(CURDATE() - INTERVAL 6 DAY, '14:00:00'), TIMESTAMP(CURDATE() - INTERVAL 6 DAY, '17:00:00'), 3, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 3.00, false, NOW() - INTERVAL 10 DAY, 2, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (3, TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '08:00:00'), TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '12:00:00'), 8, 'COMPLETED', 0.00, 169000.00, 169000.00, 0.00, 4.00, false, NOW() - INTERVAL 10 DAY, 4, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (4, TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '08:00:00'), TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '16:00:00'), 5, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 8.00, false, NOW() - INTERVAL 10 DAY, 1, 4);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (5, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '13:00:00'), 2, 'COMPLETED', 57000.00, 0.00, 57000.00, 0.00, 2.00, false, NOW() - INTERVAL 10 DAY, 2, 4);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (6, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '12:00:00'), 2, 'CANCELLED', 56000.00, 0.00, 56000.00, 0.00, 0.00, true, NOW() - INTERVAL 10 DAY, 5, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (7, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '15:00:00'), TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '17:00:00'), 4, 'CANCELLED', 66500.00, 0.00, 66500.00, 33250.00, 0.00, false, NOW() - INTERVAL 10 DAY, 4, 4);

-- Reservas futuras
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (8, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), 1, 'CONFIRMED', 0.00, 5000.00, 5000.00, 0.00, 2.00, false, NOW() - INTERVAL 2 DAY, 3, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (9, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '14:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '16:00:00'), 8, 'PENDING', 0.00, 50000.00, 50000.00, 0.00, 2.00, false, NOW() - INTERVAL 2 DAY, 1, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (10, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '13:00:00'), 7, 'CONFIRMED', 0.00, 126000.00, 126000.00, 0.00, 4.00, false, NOW() - INTERVAL 2 DAY, 4, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (11, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '11:30:00'), 3, 'PENDING', 45000.00, 0.00, 45000.00, 0.00, 0.00, false, NOW() - INTERVAL 2 DAY, 2, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (12, TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '14:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '18:00:00'), 3, 'PENDING', 0.00, 16000.00, 16000.00, 0.00, 4.00, false, NOW() - INTERVAL 2 DAY, 5, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (13, TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '08:00:00'), TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '12:00:00'), 1, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 4.00, false, NOW() - INTERVAL 2 DAY, 3, 2);

-- Reservas para probar la cancelación (RN-08): empiezan en ~1,5 h, ~5 h y ~30 h desde el arranque
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (14, FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 90 MINUTE) / 1800) * 1800), FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 90 MINUTE) / 1800) * 1800) + INTERVAL 1 HOUR, 1, 'PENDING', 12000.00, 0.00, 12000.00, 0.00, 0.00, false, NOW() - INTERVAL 1 DAY, 7, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (15, FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 5 HOUR) / 1800) * 1800), FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 5 HOUR) / 1800) * 1800) + INTERVAL 1 HOUR, 1, 'PENDING', 12000.00, 0.00, 12000.00, 0.00, 0.00, false, NOW() - INTERVAL 1 DAY, 7, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, included_hours, hours_returned, created_at, room_id, member_id) VALUES (16, FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 30 HOUR) / 1800) * 1800), FROM_UNIXTIME(CEIL(UNIX_TIMESTAMP(NOW() + INTERVAL 30 HOUR) / 1800) * 1800) + INTERVAL 1 HOUR, 1, 'PENDING', 12000.00, 0.00, 12000.00, 0.00, 0.00, false, NOW() - INTERVAL 1 DAY, 7, 5);

-- Servicios de las reservas (applied_unit_price = precio vigente al agregarlos)
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (1, 1, 6, 5000.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (3, 3, 8, 18000.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (3, 2, 50, 500.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (8, 1, 1, 5000.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (9, 1, 8, 5000.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (9, 2, 20, 500.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (10, 3, 7, 18000.00);
INSERT INTO booking_items (booking_id, service_id, quantity, applied_unit_price) VALUES (12, 4, 2, 8000.00);
