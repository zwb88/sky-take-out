-- 支付异常单：金额不符、订单不存在、状态冲突等，一律落库等人工处理
CREATE TABLE IF NOT EXISTS pay_exception (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    out_trade_no   VARCHAR(64)  NOT NULL COMMENT '商户订单号',
    transaction_id VARCHAR(64)  DEFAULT NULL COMMENT '支付流水号',
    exception_type VARCHAR(32)  NOT NULL COMMENT 'AMOUNT_MISMATCH/ORDER_NOT_FOUND/STATUS_CONFLICT/GATEWAY_ERROR',
    detail         VARCHAR(500) DEFAULT NULL COMMENT '异常详情',
    notify_body    TEXT         COMMENT '原始回调内容，便于复现',
    handled        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已人工处理 0否 1是',
    create_time    DATETIME     NOT NULL COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_out_trade_no (out_trade_no),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付异常单';
