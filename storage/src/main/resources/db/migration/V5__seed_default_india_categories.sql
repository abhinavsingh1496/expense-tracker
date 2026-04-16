-- Default India categories (is_system = true means managed by the app, not user-deletable)

INSERT INTO categories (id, name, is_system) VALUES
    ('cat-food-001',      'Food & Dining',    TRUE),
    ('cat-groceries-001', 'Groceries',        TRUE),
    ('cat-transport-001', 'Transportation',   TRUE),
    ('cat-shopping-001',  'Shopping',         TRUE),
    ('cat-entertain-001', 'Entertainment',    TRUE),
    ('cat-utilities-001', 'Utilities',        TRUE),
    ('cat-health-001',    'Healthcare',       TRUE),
    ('cat-travel-001',    'Travel',           TRUE),
    ('cat-education-001', 'Education',        TRUE),
    ('cat-invest-001',    'Investments',      TRUE),
    ('cat-transfer-001',  'Transfers',        TRUE),
    ('cat-uncategorised', 'Uncategorised',    TRUE)
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- Food & Dining rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-food-001', 'cat-food-001', 'MERCHANT', 'Zomato',     'Delivery', 10),
    ('rule-food-002', 'cat-food-001', 'MERCHANT', 'Swiggy',     'Delivery', 10),
    ('rule-food-003', 'cat-food-001', 'MERCHANT', 'McDonald',   'Fast Food', 8),
    ('rule-food-004', 'cat-food-001', 'MERCHANT', 'Dominos',    'Fast Food', 8),
    ('rule-food-005', 'cat-food-001', 'MERCHANT', 'Starbucks',  'Cafe', 8),
    ('rule-food-006', 'cat-food-001', 'MERCHANT', 'Cafe Coffee', 'Cafe', 7)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Groceries rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-groc-001', 'cat-groceries-001', 'MERCHANT', 'BigBasket',  'Online', 10),
    ('rule-groc-002', 'cat-groceries-001', 'MERCHANT', 'Grofers',    'Online', 10),
    ('rule-groc-003', 'cat-groceries-001', 'MERCHANT', 'Blinkit',    'Quick Commerce', 10),
    ('rule-groc-004', 'cat-groceries-001', 'MERCHANT', 'Zepto',      'Quick Commerce', 10),
    ('rule-groc-005', 'cat-groceries-001', 'MERCHANT', 'Reliance Fresh', 'Offline', 7),
    ('rule-groc-006', 'cat-groceries-001', 'MERCHANT', 'DMart',      'Offline', 7)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Transportation rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-trans-001', 'cat-transport-001', 'MERCHANT', 'Uber',    'Cab', 10),
    ('rule-trans-002', 'cat-transport-001', 'MERCHANT', 'Ola',     'Cab', 10),
    ('rule-trans-003', 'cat-transport-001', 'MERCHANT', 'Rapido',  'Bike', 9),
    ('rule-trans-004', 'cat-transport-001', 'MERCHANT', 'BMTC',    'Bus', 8),
    ('rule-trans-005', 'cat-transport-001', 'MERCHANT', 'IRCTC',   'Train', 9),
    ('rule-trans-006', 'cat-transport-001', 'MERCHANT', 'IndiGo',  'Flight', 9),
    ('rule-trans-007', 'cat-transport-001', 'MERCHANT', 'Air India', 'Flight', 9),
    ('rule-trans-008', 'cat-transport-001', 'MERCHANT', 'Petrol',  'Fuel', 8)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Shopping rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-shop-001', 'cat-shopping-001', 'MERCHANT', 'Amazon',   'Online', 10),
    ('rule-shop-002', 'cat-shopping-001', 'MERCHANT', 'Flipkart', 'Online', 10),
    ('rule-shop-003', 'cat-shopping-001', 'MERCHANT', 'Myntra',   'Fashion', 9),
    ('rule-shop-004', 'cat-shopping-001', 'MERCHANT', 'Ajio',     'Fashion', 9),
    ('rule-shop-005', 'cat-shopping-001', 'MERCHANT', 'Nykaa',    'Beauty', 8)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Entertainment rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-ent-001', 'cat-entertain-001', 'MERCHANT', 'Netflix',   'Streaming', 10),
    ('rule-ent-002', 'cat-entertain-001', 'MERCHANT', 'Hotstar',   'Streaming', 10),
    ('rule-ent-003', 'cat-entertain-001', 'MERCHANT', 'Amazon Prime', 'Streaming', 10),
    ('rule-ent-004', 'cat-entertain-001', 'MERCHANT', 'Sony LIV',  'Streaming', 9),
    ('rule-ent-005', 'cat-entertain-001', 'MERCHANT', 'BookMyShow', 'Events', 9),
    ('rule-ent-006', 'cat-entertain-001', 'MERCHANT', 'Spotify',   'Music', 8)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Utilities rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-util-001', 'cat-utilities-001', 'MERCHANT', 'BESCOM',   'Electricity', 10),
    ('rule-util-002', 'cat-utilities-001', 'MERCHANT', 'Airtel',   'Mobile', 10),
    ('rule-util-003', 'cat-utilities-001', 'MERCHANT', 'Jio',      'Mobile', 10),
    ('rule-util-004', 'cat-utilities-001', 'MERCHANT', 'Vi ',      'Mobile', 10),
    ('rule-util-005', 'cat-utilities-001', 'MERCHANT', 'BSNL',     'Mobile', 9),
    ('rule-util-006', 'cat-utilities-001', 'MERCHANT', 'BWSSB',    'Water', 9),
    ('rule-util-007', 'cat-utilities-001', 'MERCHANT', 'Tata Sky', 'DTH', 7),
    ('rule-util-008', 'cat-utilities-001', 'MERCHANT', 'ACT Fibernet', 'Broadband', 8)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);

-- Healthcare rules
INSERT INTO category_rules (id, category_id, match_type, pattern, sub_category, priority) VALUES
    ('rule-hlth-001', 'cat-health-001', 'MERCHANT', 'Apollo',     'Pharmacy', 10),
    ('rule-hlth-002', 'cat-health-001', 'MERCHANT', 'Practo',     'Consultation', 10),
    ('rule-hlth-003', 'cat-health-001', 'MERCHANT', 'PharmEasy',  'Pharmacy', 9),
    ('rule-hlth-004', 'cat-health-001', 'MERCHANT', '1mg',        'Pharmacy', 9),
    ('rule-hlth-005', 'cat-health-001', 'MERCHANT', 'Netmeds',    'Pharmacy', 9)
ON DUPLICATE KEY UPDATE pattern = VALUES(pattern);
