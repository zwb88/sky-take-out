package com.sky.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 支付结果回调请求体（模拟微信 V3 的 resource 解密后内容）
 */
@Data
public class PayNotifyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商户订单号 */
    private String orderNumber;

    /** 支付流水号 */
    private String transactionId;

    /** 支付状态：success / failed / cancelled */
    private String status;

    /** 实付金额，单位元 */
    private BigDecimal amount;
}
