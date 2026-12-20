package com.cpsharing.mapper;

import com.cpsharing.entity.PricePlan;

public interface PricePlanMapper {
    PricePlan selectActive();

    int update(PricePlan plan);
}
