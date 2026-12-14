package com.sky.task;

import com.sky.entity.Orders;
import com.sky.gateway.PaymentGateway;
import com.sky.mapper.OrderMapper;
import com.sky.service.PaymentCompensationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付补偿任务：回调会丢，不能只靠对方重试。
 *
 * 每 60 秒扫一次「待付款且超过 10 分钟」的订单，
 * 只处理「已经发起过支付、流水停在支付中」的单——用户压根没点支付的，不去打扰网关。
 * 查到 success 就补跑一次 paySuccess，幂等由条件更新保证。
 */
@Slf4j
@Component
public class PaymentCompensationTask {

    /** 超过多少分钟还没结果，就主动去查 */
    private static final int TIMEOUT_MINUTES = 10;

    /** 单次最多处理多少笔，避免一批把调度线程占满 */
    private static final int BATCH_SIZE = 20;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired(required = false)
    private PaymentGateway paymentGateway;

    @Autowired
    private PaymentCompensationService paymentCompensationService;

    @Scheduled(initialDelay = 30_000, fixedDelay = 60_000)
    public void compensateTimeoutOrders() {
        if (paymentGateway == null) {
            return;
        }

        LocalDateTime deadline = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);
        List<Orders> candidates = orderMapper.listTimeoutUnpaid(
                Orders.PENDING_PAYMENT, deadline, BATCH_SIZE);

        if (candidates.isEmpty()) {
            return;
        }
        log.info("[补偿] 待核对订单 {} 笔", candidates.size());

        for (Orders order : candidates) {
            try {
                paymentCompensationService.compensateOne(order);
            } catch (Exception e) {
                // 单笔失败不影响其他订单，下一轮还会再试
                log.error("[补偿] 单笔处理异常: orderNumber={}", order.getNumber(), e);
            }
        }
    }

}
