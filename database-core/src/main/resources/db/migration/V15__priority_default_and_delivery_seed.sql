-- ============================================================
-- V15: two mistakes in earlier migrations, corrected going forward
-- ============================================================

-- V12 changed the stored priorities to lowercase but left V10's column default 'NORMAL'
-- in place. A row inserted without a priority was therefore never found by
-- findByPriority(NORMAL), which searches for 'normal'.
ALTER TABLE product ALTER COLUMN priority SET DEFAULT 'normal';
-- The rows that were inserted that way since V12.
UPDATE product SET priority = LOWER(priority) WHERE priority <> LOWER(priority);

-- Interview question 10 asks for restaurants with at least 4 ratings, none below 4.
-- V5 gave no restaurant 4 ratings, so the query returned nothing. This is Sushi Star's fourth.
INSERT INTO deliveries (order_id, restaurant, amount, rating) VALUES (11, 'Sushi Star', 520, 5)
ON CONFLICT (order_id) DO NOTHING;
