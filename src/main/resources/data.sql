-- src/main/resources/data.sql

-- ==================== SIZES ====================
-- Giày (EU sizes)
INSERT INTO `sizes` (`name`) SELECT '35 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '35 EU');
INSERT INTO `sizes` (`name`) SELECT '36 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '36 EU');
INSERT INTO `sizes` (`name`) SELECT '37 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '37 EU');
INSERT INTO `sizes` (`name`) SELECT '38 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '38 EU');
INSERT INTO `sizes` (`name`) SELECT '39 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '39 EU');
INSERT INTO `sizes` (`name`) SELECT '40 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '40 EU');
INSERT INTO `sizes` (`name`) SELECT '41 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '41 EU');
INSERT INTO `sizes` (`name`) SELECT '42 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '42 EU');
INSERT INTO `sizes` (`name`) SELECT '43 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '43 EU');
INSERT INTO `sizes` (`name`) SELECT '44 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '44 EU');
INSERT INTO `sizes` (`name`) SELECT '45 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '45 EU');
-- Legacy shoe sizes (kept for backward compat)
INSERT INTO `sizes` (`name`) SELECT '6 EU'  WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '6 EU');
INSERT INTO `sizes` (`name`) SELECT '6.5 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '6.5 EU');
INSERT INTO `sizes` (`name`) SELECT '7 EU'  WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '7 EU');
INSERT INTO `sizes` (`name`) SELECT '7.5 EU' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '7.5 EU');
INSERT INTO `sizes` (`name`) SELECT '8 EU'  WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '8 EU');

-- Quần áo (letter sizes)
INSERT INTO `sizes` (`name`) SELECT 'XS'  WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = 'XS');
INSERT INTO `sizes` (`name`) SELECT 'S'   WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = 'S');
INSERT INTO `sizes` (`name`) SELECT 'M'   WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = 'M');
INSERT INTO `sizes` (`name`) SELECT 'L'   WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = 'L');
INSERT INTO `sizes` (`name`) SELECT 'XL'  WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = 'XL');
INSERT INTO `sizes` (`name`) SELECT '2XL' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '2XL');
INSERT INTO `sizes` (`name`) SELECT '3XL' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '3XL');

-- Quần số (inch)
INSERT INTO `sizes` (`name`) SELECT '28' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '28');
INSERT INTO `sizes` (`name`) SELECT '29' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '29');
INSERT INTO `sizes` (`name`) SELECT '30' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '30');
INSERT INTO `sizes` (`name`) SELECT '31' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '31');
INSERT INTO `sizes` (`name`) SELECT '32' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '32');
INSERT INTO `sizes` (`name`) SELECT '34' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '34');
INSERT INTO `sizes` (`name`) SELECT '36' WHERE NOT EXISTS (SELECT 1 FROM `sizes` WHERE `name` = '36');

-- ==================== PAYMENT & SHIPPING ====================
INSERT INTO `payment_method` (`name`)
SELECT 'paypal' WHERE NOT EXISTS (SELECT 1 FROM `payment_method` WHERE `name` = 'paypal');

INSERT INTO `payment_method` (`name`)
SELECT 'shipcod' WHERE NOT EXISTS (SELECT 1 FROM `payment_method` WHERE `name` = 'shipcod');

INSERT INTO `payment_method` (`name`)
SELECT 'vnpay' WHERE NOT EXISTS (SELECT 1 FROM `payment_method` WHERE LOWER(`name`) = 'vnpay');

INSERT INTO `shipping_method` (`name`, `payment_method_id`)
SELECT 'ghtk', 2
    WHERE NOT EXISTS (
    SELECT 1 FROM `shipping_method`
    WHERE `name` = 'ghtk' OR `payment_method_id` = 2
);

INSERT INTO `shipping_method` (`name`, `payment_method_id`)
SELECT 'aha move', 2
    WHERE NOT EXISTS (
    SELECT 1 FROM `shipping_method`
    WHERE `name` = 'aha move' OR `payment_method_id` = 2
);
