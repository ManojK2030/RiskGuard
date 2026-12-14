-- Default scoring rules, inserted only when the table is empty.
INSERT INTO scoring_rules (rule_name, rule_type, threshold_value, weight, active)
SELECT * FROM (
    SELECT 'Large transaction amount' AS rule_name, 'THRESHOLD_CHECK' AS rule_type, 10000.00 AS threshold_value, 2.00 AS weight, 1 AS active
    UNION ALL SELECT 'High transaction velocity (24h)', 'VELOCITY_CHECK', 5.00, 1.50, 1
    UNION ALL SELECT 'Blacklisted account', 'BLACKLIST_CHECK', NULL, 3.00, 1
) AS defaults
WHERE NOT EXISTS (SELECT 1 FROM scoring_rules);
