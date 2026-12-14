package com.sky.service.impl;

import com.sky.dto.PayNotifyDTO;
import com.sky.entity.PayException;
import com.sky.mapper.PayExceptionMapper;
import com.sky.service.PayExceptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PayExceptionServiceImpl implements PayExceptionService {

    @Autowired
    private PayExceptionMapper payExceptionMapper;

    /**
     * 必须新开事务：调用方（handleNotify）的业务事务回滚时，
     * 异常记录要活下来——恰恰是业务炸了的时候最需要这条记录。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(PayNotifyDTO dto, String rawBody, String type, String detail) {
        payExceptionMapper.insert(PayException.builder()
                .outTradeNo(dto.getOrderNumber())
                .transactionId(dto.getTransactionId())
                .exceptionType(type)
                .detail(detail)
                .notifyBody(rawBody)
                .handled(0)
                .createTime(LocalDateTime.now())
                .build());
    }
}
