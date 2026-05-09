package com.freshman.checkin.mapper;

import com.freshman.checkin.vo.AbnormalStudentVO;
import com.freshman.checkin.vo.AdminOverviewStatisticsVO;
import com.freshman.checkin.vo.CollegeStatisticsVO;
import com.freshman.checkin.vo.CounselorStatisticsVO;
import com.freshman.checkin.vo.IssuedItemStatisticsVO;
import com.freshman.checkin.vo.MaterialStatisticsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StatisticsMapper {

    AdminOverviewStatisticsVO selectAdminOverviewStatistics();

    List<CollegeStatisticsVO> selectCollegeStatistics();

    List<MaterialStatisticsVO> selectMaterialStatistics();

    List<IssuedItemStatisticsVO> selectIssuedItemStatistics();

    List<AbnormalStudentVO> selectAbnormalStudents();

    CounselorStatisticsVO selectCounselorStatistics(@Param("classIds") List<Long> classIds);
}
