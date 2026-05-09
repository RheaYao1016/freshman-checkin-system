package com.freshman.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshman.checkin.entity.ClassCounselor;
import com.freshman.checkin.vo.CounselorClassVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ClassCounselorMapper extends BaseMapper<ClassCounselor> {

    List<Long> selectClassIdsByUserId(@Param("userId") Long userId);

    List<CounselorClassVO> selectCounselorClassesByUserId(@Param("userId") Long userId);
}
