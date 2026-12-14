package com.sky.service.impl;

import com.sky.constant.PaymentConstant;
import com.sky.entity.Orders;
import com.sky.entity.PaymentRecord;
import com.sky.gateway.PaymentGateway;
import com.sky.mapper.PaymentRecordMapper;
import com.sky.service.OrderService;
import com.sky.service.PaymentCompensationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class PaymentCompensationServiceImpl implements PaymentCompensationService {

    @Autowired
    private PaymentRecordMapper paymentRecordMapper;

    @Autowired(required = false)
    private PaymentGateway paymentGateway;

    @Autowired
    private OrderService orderService;

    @Override
    @Transactional
    public void compensateOne(Orders order) {
        PaymentRecord record = paymentRecordMapper.getByOutTradeNo(order.getNumber());

        // 没发起过支付，或者流水已经终结，都不需要查
        if (record == null
                || !Integer.valueOf(PaymentConstant.PAYMENT_PROCESSING).equals(record.getPayStatus())) {
            return;
        }

        PaymentGateway.PaymentResult result =
                paymentGateway.query(order.getNumber(), record.getTransactionId());

        if (!"success".equals(result.getStatus())) {
            log.info("[补偿] 查询结果为非成功: orderNumber={}, status={}",
                    order.getNumber(), result.getStatus());
            return;
        }

        boolean firstTime = orderService.paySuccess(order.getNumber());

        // 条件更新：只有流水仍处于「支付中」才覆盖，避免把回调线程已写入的终态改回去
        int rows = paymentRecordMapper.markSuccessIfProcessing(
                order.getNumber(),
                PaymentConstant.PAYMENT_SUCCESS,
                result.getTransactionId(),
                LocalDateTime.now(),
                PaymentConstant.PAYMENT_PROCESSING);

        if (rows == 0) {
            log.info("[补偿] 流水已被其他线程改为终态，放弃更新: orderNumber={}", order.getNumber());
            return;
        }

        log.info("[补偿] 补单成功: orderNumber={}, 是否首次处理={}", order.getNumber(), firstTime);
    }
}
