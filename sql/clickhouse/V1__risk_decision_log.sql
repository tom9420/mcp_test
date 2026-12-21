-- Risk decision logs are not stored on wallet primaries.
-- Full stream: application/Kafka -> ClickHouse.
CREATE TABLE IF NOT EXISTS risk_decision_log
(
    request_id String,
    scene String,
    user_id Nullable(Int64),
    decision String,
    rule_code Nullable(String),
    created_at DateTime64(3, 'UTC')
)
ENGINE = MergeTree
PARTITION BY toDate(created_at)
ORDER BY (scene, request_id, created_at);
