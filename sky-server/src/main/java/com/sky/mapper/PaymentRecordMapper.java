package com.sky.mapper;

import com.sky.entity.PaymentRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface PaymentRecordMapper {

    /**
     * 插入支付记录
     */
    void insert(PaymentRecord record);

    /**
     * 根据商户订单号查询
     */
    @Select("select * from payment_record where out_trade_no = #{outTradeNo}")
    PaymentRecord getByOutTradeNo(String outTradeNo);

    /**
     * 根据主键查询
     */
    @Select("select * from payment_record where id = #{id}")
    PaymentRecord getById(Long id);

    /**
     * 根据支付流水号查询
     */
    @Select("select * from payment_record where transaction_id = #{transactionId}")
    PaymentRecord getByTransactionId(String transactionId);

    /**
     * 更新支付记录
     */
    void update(PaymentRecord record);

    /**
     * 仅当流水仍处于「支付中」时才标记成功，避免覆盖其他线程已写入的终态与 transactionId
     */
    @Update("update payment_record set pay_status = #{successStatus}, " +
            "transaction_id = #{transactionId}, finish_time = #{finishTime} " +
            "where out_trade_no = #{outTradeNo} and pay_status = #{processingStatus}")
    int markSuccessIfProcessing(@Param("outTradeNo") String outTradeNo,
                                @Param("successStatus") Integer successStatus,
                                @Param("transactionId") String transactionId,
                                @Param("finishTime") LocalDateTime finishTime,
                                @Param("processingStatus") Integer processingStatus);
}
