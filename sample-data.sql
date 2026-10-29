USE bidding_service;

-- Preconditions:
-- - The application must create the database tables first.
-- - Run the script only once against the intended database because each execution inserts new sample records.
-- - The script does not delete or overwrite existing records.

-- 1. Sealed Tender Event
INSERT INTO auction_events (title, description, type, creator_id, closing_time, created_at)
VALUES ('Procurement of 500 Office Chairs', 'Sealed tender for 500 ergonomic office chairs.', 'SEALED_TENDER', 100, DATE_ADD(NOW(), INTERVAL 5 DAY), NOW());
SET @sealed_event_id = LAST_INSERT_ID();

-- Bids for Sealed Tender
INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@sealed_event_id, 101, 11000, DATE_SUB(NOW(), INTERVAL 1 HOUR));
SET @bid_101_id = LAST_INSERT_ID();

-- Bid History for Bidder 101's earlier bid
INSERT INTO bid_history (bid_id, bidder_id, previous_amount, previous_submitted_at, changed_at)
VALUES (@bid_101_id, 101, 12000, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR));

INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@sealed_event_id, 102, 10500, DATE_SUB(NOW(), INTERVAL 2 HOUR));

INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@sealed_event_id, 103, 12500, DATE_SUB(NOW(), INTERVAL 30 MINUTE));

-- 2. Open Auction Event
INSERT INTO auction_events (title, description, type, creator_id, closing_time, created_at)
VALUES ('Surplus Industrial Equipment Auction', 'Public auction for surplus manufacturing machinery.', 'OPEN_AUCTION', 200, DATE_ADD(NOW(), INTERVAL 3 DAY), NOW());
SET @open_event_id = LAST_INSERT_ID();

-- Bids for Open Auction
INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@open_event_id, 201, 4500, DATE_SUB(NOW(), INTERVAL 4 HOUR));

INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@open_event_id, 202, 5000, DATE_SUB(NOW(), INTERVAL 3 HOUR));

INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@open_event_id, 201, 5800, DATE_SUB(NOW(), INTERVAL 2 HOUR));

INSERT INTO bids (event_id, bidder_id, amount, submitted_at)
VALUES (@open_event_id, 203, 6200, DATE_SUB(NOW(), INTERVAL 1 HOUR));