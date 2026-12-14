-- A category may have a monthly budget in cents (RF-18, IMP-74); NULL means none, so the overview estimates it (RN-31).
ALTER TABLE category ADD COLUMN budget INTEGER;
