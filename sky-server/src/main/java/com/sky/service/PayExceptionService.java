package com.sky.service;

import com.sky.dto.PayNotifyDTO;

/**
 * 支付异常单服务
 */
public interface PayExceptionService {

    /**
     * 记录支付异常单
     *
     * @param dto     回调业务字段
     * @param rawBody 原始回调报文
     * @param type    异常类型
     * @param detail  异常详情
     */
    void record(PayNotifyDTO dto, String rawBody, String type, String detail);
}
