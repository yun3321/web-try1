package com.cpsharing.mapper;

import com.cpsharing.entity.Eval;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface EvalMapper {
    int insert(Eval eval);

    List<Eval> selectAll();

    List<Eval> selectByUser(@Param("userId") Long userId);

    List<Map<String, Object>> avgScoreByStation();

    Map<String, Object> avgScore();
}
