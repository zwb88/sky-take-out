package com.sky.service;

import com.sky.entity.Orders;

/**
 * 支付补偿服务
 */
public interface PaymentCompensationService {

    /**
     * 补偿单笔超时订单
     *
     * @param order 待核对的订单
     */
    void compensateOne(Orders order);
}
