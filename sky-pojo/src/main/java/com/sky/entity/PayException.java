package com.sky.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 支付异常单
 * 金额不符、订单不存在、状态冲突等无法自动处理的回调结果，统一落库，等人工核对。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayException implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 商户订单号 */
    private String outTradeNo;

    /** 支付流水号 */
    private String transactionId;

    /** 异常类型：AMOUNT_MISMATCH / ORDER_NOT_FOUND / STATUS_CONFLICT / GATEWAY_ERROR */
    private String exceptionType;

    /** 异常详情 */
    private String detail;

    /** 原始回调内容，便于复现 */
    private String notifyBody;

    /** 是否已人工处理 0 否 1 是 */
    private Integer handled;

    private LocalDateTime createTime;
}
