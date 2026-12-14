package com.sky.mapper;

import com.sky.entity.PayException;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PayExceptionMapper {

    @Insert("insert into pay_exception " +
            "(out_trade_no, transaction_id, exception_type, detail, notify_body, handled, create_time) " +
            "values (#{outTradeNo}, #{transactionId}, #{exceptionType}, #{detail}, #{notifyBody}, " +
            "#{handled}, #{createTime})")
    void insert(PayException payException);

    @Select("select * from pay_exception where handled = 0 order by create_time desc")
    List<PayException> listUnhandled();
}
