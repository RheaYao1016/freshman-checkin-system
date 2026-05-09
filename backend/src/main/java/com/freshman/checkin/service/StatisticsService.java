package com.freshman.checkin.service;

import com.freshman.checkin.vo.AbnormalStudentVO;
import com.freshman.checkin.vo.AdminOverviewStatisticsVO;
import com.freshman.checkin.vo.CollegeStatisticsVO;
import com.freshman.checkin.vo.IssuedItemStatisticsVO;
import com.freshman.checkin.vo.MaterialStatisticsVO;

import java.util.List;

public interface StatisticsService {

    AdminOverviewStatisticsVO getAdminOverviewStatistics();

    List<CollegeStatisticsVO> getCollegeStatistics();

    List<MaterialStatisticsVO> getMaterialStatistics();

    List<IssuedItemStatisticsVO> getIssuedItemStatistics();

    List<AbnormalStudentVO> getAbnormalStudents();
}
