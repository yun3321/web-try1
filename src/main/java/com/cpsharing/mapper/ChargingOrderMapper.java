package com.cpsharing.mapper;

import com.cpsharing.entity.ChargingOrder;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface ChargingOrderMapper {
    int insert(ChargingOrder order);

    ChargingOrder selectById(@Param("id") Long id);

    ChargingOrder selectRunningByDevice(@Param("deviceId") Long deviceId);

    ChargingOrder selectRunningByUser(@Param("userId") Long userId);

    List<ChargingOrder> selectByUser(@Param("userId") Long userId);

    List<ChargingOrder> selectAll(@Param("status") Integer status, @Param("stationId") Long stationId);

    int finishOrder(@Param("id") Long id,
                    @Param("endTime") LocalDateTime endTime,
                    @Param("powerKwh") java.math.BigDecimal powerKwh,
                    @Param("durationMin") Integer durationMin,
                    @Param("elecFee") java.math.BigDecimal elecFee,
                    @Param("serviceFee") java.math.BigDecimal serviceFee,
                    @Param("totalFee") java.math.BigDecimal totalFee,
                    @Param("priceType") String priceType,
                    @Param("status") Integer status);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status,
                     @Param("payTime") LocalDateTime payTime);

    /** 近 N 天每天充电量与收入 */
    List<Map<String, Object>> statDaily(@Param("days") Integer days);

    /** 按站点的收入与充电量 */
    List<Map<String, Object>> statByStation();

    /** 按峰谷时段统计 */
    List<Map<String, Object>> statByPriceType();

    /** 汇总：总充电量、总收入、订单数 */
    Map<String, Object> statSummary();
}
