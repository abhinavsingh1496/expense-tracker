-- Default India categories (is_system = true means managed by the app, not user-deletable)

INSERT INTO categories (id, name, is_system)
VALUES ('2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'Food & Dining', TRUE),
       ('4777a7b6-21e0-4295-9487-732c90aab103', 'Groceries', TRUE),
       ('38cee380-d319-4122-a941-791e467c0373', 'Transportation', TRUE),
       ('e661c5d2-6658-433d-aedb-0d3b0678d424', 'Shopping', TRUE),
       ('fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'Entertainment', TRUE),
       ('2403b447-9ef0-4547-a206-65f8bda94161', 'Utilities', TRUE),
       ('8f60b27e-a803-48b4-93c4-4a4a5c818315', 'Healthcare', TRUE),
       ('b9a43331-ba17-4a43-a13a-2a03167aa59b', 'Travel', TRUE),
       ('fa70aa26-87ea-40da-a775-7cbe1ad084cf', 'Education', TRUE),
       ('e8a093c0-8015-41af-94ea-705dbc067c94', 'Investments', TRUE),
       ('44025623-8fdb-4bb9-84b7-e0347b9746b7', 'Transfers', TRUE),
       ('ad8d01cd-325e-4063-839f-760b4d7b4bbf', 'Uncategorised', TRUE)
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- Food & Dining rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'Zomato', 'Delivery', 10),
       (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'Swiggy', 'Delivery', 10),
       (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'McDonald', 'Fast Food', 8),
       (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'Dominos', 'Fast Food', 8),
       (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'Starbucks', 'Cafe', 8),
       (UUID(), '2509c5c8-80f6-4e5c-adb6-b1133852c4c8', 'MERCHANT', 'Cafe Coffee', 'Cafe', 7);

-- Groceries rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'BigBasket', 'Online', 10),
       (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'Grofers', 'Online', 10),
       (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'Blinkit', 'Quick Commerce', 10),
       (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'Zepto', 'Quick Commerce', 10),
       (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'Reliance Fresh', 'Offline', 7),
       (UUID(), '4777a7b6-21e0-4295-9487-732c90aab103', 'MERCHANT', 'DMart', 'Offline', 7);

-- Transportation rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'Uber', 'Cab', 10),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'Ola', 'Cab', 10),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'Rapido', 'Bike', 9),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'BMTC', 'Bus', 8),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'IRCTC', 'Train', 9),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'IndiGo', 'Flight', 9),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'Air India', 'Flight', 9),
       (UUID(), '38cee380-d319-4122-a941-791e467c0373', 'MERCHANT', 'Petrol', 'Fuel', 8);

-- Shopping rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), 'e661c5d2-6658-433d-aedb-0d3b0678d424', 'MERCHANT', 'Amazon', 'Online', 10),
       (UUID(), 'e661c5d2-6658-433d-aedb-0d3b0678d424', 'MERCHANT', 'Flipkart', 'Online', 10),
       (UUID(), 'e661c5d2-6658-433d-aedb-0d3b0678d424', 'MERCHANT', 'Myntra', 'Fashion', 9),
       (UUID(), 'e661c5d2-6658-433d-aedb-0d3b0678d424', 'MERCHANT', 'Ajio', 'Fashion', 9),
       (UUID(), 'e661c5d2-6658-433d-aedb-0d3b0678d424', 'MERCHANT', 'Nykaa', 'Beauty', 8);

-- Entertainment rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'Netflix', 'Streaming', 10),
       (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'Hotstar', 'Streaming', 10),
       (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'Amazon Prime', 'Streaming', 10),
       (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'Sony LIV', 'Streaming', 9),
       (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'BookMyShow', 'Events', 9),
       (UUID(), 'fa37bd28-7648-404e-a7f2-c9cb10bfdef7', 'MERCHANT', 'Spotify', 'Music', 8);

-- Utilities rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'BESCOM', 'Electricity', 10),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'Airtel', 'Mobile', 10),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'Jio', 'Mobile', 10),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'Vi ', 'Mobile', 10),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'BSNL', 'Mobile', 9),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'BWSSB', 'Water', 9),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'Tata Sky', 'DTH', 7),
       (UUID(), '2403b447-9ef0-4547-a206-65f8bda94161', 'MERCHANT', 'ACT Fibernet', 'Broadband', 8);

-- Healthcare rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority)
VALUES (UUID(), '8f60b27e-a803-48b4-93c4-4a4a5c818315', 'MERCHANT', 'Apollo', 'Pharmacy', 10),
       (UUID(), '8f60b27e-a803-48b4-93c4-4a4a5c818315', 'MERCHANT', 'Practo', 'Consultation', 10),
       (UUID(), '8f60b27e-a803-48b4-93c4-4a4a5c818315', 'MERCHANT', 'PharmEasy', 'Pharmacy', 9),
       (UUID(), '8f60b27e-a803-48b4-93c4-4a4a5c818315', 'MERCHANT', '1mg', 'Pharmacy', 9),
       (UUID(), '8f60b27e-a803-48b4-93c4-4a4a5c818315', 'MERCHANT', 'Netmeds', 'Pharmacy', 9);
