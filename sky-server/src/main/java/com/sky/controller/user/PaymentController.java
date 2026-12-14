package com.sky.controller.user;

import com.alibaba.fastjson.JSON;
import com.sky.constant.PaymentConstant;
import com.sky.dto.MockPaymentDTO;
import com.sky.dto.PayNotifyDTO;
import com.sky.result.Result;
import com.sky.service.PaymentService;
import com.sky.utils.PaySignUtil;
import com.sky.vo.PaymentResultVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import org.springframework.util.StreamUtils;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * 模拟支付相关接口
 */
@RestController
@RequestMapping("/user/payment")
@Slf4j
@Api(tags = "用户端-模拟支付接口")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /** 回调验签密钥（模拟微信平台证书体系，用 HMAC 做同构实现） */
    @Value("${pay.notify.secret:sky-take-out-notify-2026}")
    private String notifySecret;

    /**
     * 发起模拟支付
     */
    @PostMapping("/prepay")
    @ApiOperation("发起模拟支付")
    public Result<PaymentResultVO> prepay(@RequestBody MockPaymentDTO dto) {
        log.info("[Payment] 发起模拟支付: dto={}", dto);
        dto.setPayMethod(dto.getPayMethod() == null ? PaymentConstant.PAY_METHOD_MOCK : dto.getPayMethod());
        PaymentResultVO vo = paymentService.prepay(dto);
        return Result.success(vo);
    }

    /**
     * 查询支付结果（会触发模拟延迟并返回最终状态）
     */
    @GetMapping("/query")
    @ApiOperation("查询支付结果（触发模拟延迟）")
    public Result<PaymentResultVO> query(@RequestParam String orderNumber) {
        log.info("[Payment] 查询支付结果: orderNumber={}", orderNumber);
        PaymentResultVO vo = paymentService.queryAndFinalize(orderNumber);
        return Result.success(vo);
    }

    /**
     * 快速查询（不触发延迟，直接返回当前记录状态）
     */
    @GetMapping("/status")
    @ApiOperation("快速查询支付状态")
    public Result<PaymentResultVO> status(@RequestParam String orderNumber) {
        PaymentResultVO vo = paymentService.getStatus(orderNumber);
        return Result.success(vo);
    }

    /**
     * 关闭/取消支付
     */
    @PostMapping("/close")
    @ApiOperation("关闭/取消支付")
    public Result<PaymentResultVO> close(@RequestParam String orderNumber) {
        log.info("[Payment] 关闭支付: orderNumber={}", orderNumber);
        PaymentResultVO vo = paymentService.close(orderNumber);
        return Result.success(vo);
    }

    /**
     * 模拟退款
     */
    @PostMapping("/refund")
    @ApiOperation("模拟退款")
    public Result<PaymentResultVO> refund(@RequestParam String orderNumber,
                                          @RequestParam(required = false) BigDecimal amount) {
        log.info("[Payment] 模拟退款: orderNumber={}, amount={}", orderNumber, amount);
        PaymentResultVO vo = paymentService.refund(orderNumber, amount);
        return Result.success(vo);
    }

    /**
     * 支付结果回调（模拟）。
     *
     * 真实微信支付是 POST 到 notify_url，带 Wechatpay-Signature 等 4 个 header，
     * 用平台证书公钥验签、APIv3 密钥解密。本项目没有商户号，用 HMAC 做同构实现：
     *   签名串 = timestamp + "\n" + nonce + "\n" + body
     *   验签不通过直接 401，业务代码一行都不进。
     *
     * 该路径已在 WebMvcConfiguration 中放行，回调不带用户登录态。
     */
    @PostMapping("/notify")
    @ApiOperation("支付结果回调（模拟，HMAC 验签）")
    public Result<Void> notify(HttpServletRequest request,
                               @RequestHeader(value = "X-Pay-Signature", required = false) String signature,
                               @RequestHeader(value = "X-Pay-Timestamp", required = false) String timestamp,
                               @RequestHeader(value = "X-Pay-Nonce", required = false) String nonce,
                               HttpServletResponse response) throws IOException {

        // 验签必须基于「原始报文」：一旦让框架把 JSON 反序列化成对象再转回字符串，
        // 字段顺序、空格、转义都可能变，签名必然对不上。所以这里直接读请求流。
        String body = new String(StreamUtils.copyToByteArray(request.getInputStream()), StandardCharsets.UTF_8);

        if (!PaySignUtil.verify(notifySecret, timestamp, nonce, body, signature, 300)) {
            log.warn("[Payment] 回调验签失败，拒绝处理: timestamp={}, signature={}", timestamp, signature);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return Result.error("签名校验失败");
        }

        // 防重放：同一 nonce 在时间窗内只放行一次（原子 SET NX，不能用先 GET 再 SET）
        try {
            String nonceKey = "pay:nonce:" + nonce;
            Boolean firstSeen = stringRedisTemplate.opsForValue()
                    .setIfAbsent(nonceKey, "1", 300, TimeUnit.SECONDS);   // 和时间窗同长
            if (Boolean.FALSE.equals(firstSeen)) {
                log.warn("[Payment] 重复放行拦截: nonce={}", nonce);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return Result.error("重复请求");
            }
        } catch (Exception ex) {
            // Redis 挂了降级放行：防重放暂时失效，但幂等还在，不能因此拒绝所有支付回调
            log.warn("[Payment] nonce 去重失败，降级放行: nonce={}", nonce, ex);
        }

        PayNotifyDTO dto = JSON.parseObject(body, PayNotifyDTO.class);
        paymentService.handleNotify(dto, body);
        return Result.success();
    }
}
