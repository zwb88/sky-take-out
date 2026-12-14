package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface OrderMapper {

    /**
     * 向订单中插入一条数据
     * @param order
     */
    void insert(Orders order);

    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);

    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);

    /**
     * 支付成功：带状态条件的更新，用于回调幂等
     * 只有当前仍是「待支付」的订单才会被改；返回 0 表示已经处理过，不再重复发货
     */
    int paySuccessIfPending(@Param("id") Long id,
                            @Param("pendingStatus") Integer pendingStatus,
                            @Param("paidStatus") Integer paidStatus,
                            @Param("paidPayStatus") Integer paidPayStatus,
                            @Param("checkoutTime") LocalDateTime checkoutTime);

    /**
     * 查询历史订单-分页查询
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据id查询订单
     * @param orderId
     * @return
     */
    @Select("select * from orders where id = #{orderId}")
    Orders getById(Long orderId);

    /**
     * 根据状态统计订单数量
     * @param toBeConfirmed
     * @return
     */
    @Select("select count(id) from orders where status = #{status}")
    Integer countStatus(Integer toBeConfirmed);

    /**
     * 查询超时未支付的订单，用于定时任务主动查单补偿
     */
    @Select("select * from orders where status = #{status} and order_time < #{deadline} " +
            "order by order_time asc limit #{limit}")
    java.util.List<Orders> listTimeoutUnpaid(@Param("status") Integer status,
                                             @Param("deadline") LocalDateTime deadline,
                                             @Param("limit") Integer limit);
}
