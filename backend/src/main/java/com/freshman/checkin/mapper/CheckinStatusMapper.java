package com.freshman.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshman.checkin.entity.CheckinStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CheckinStatusMapper extends BaseMapper<CheckinStatus> {

    int confirmPay(@Param("studentId") Long studentId, @Param("operatorId") Long operatorId);

    int confirmRegister(@Param("studentId") Long studentId, @Param("operatorId") Long operatorId);

    int finalCheckin(@Param("studentId") Long studentId,
                     @Param("operatorId") Long operatorId,
                     @Param("version") Integer version,
                     @Param("remark") String remark);
}
