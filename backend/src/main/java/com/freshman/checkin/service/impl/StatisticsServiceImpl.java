package com.freshman.checkin.service.impl;

import com.freshman.checkin.mapper.StatisticsMapper;
import com.freshman.checkin.service.StatisticsService;
import com.freshman.checkin.vo.AbnormalStudentVO;
import com.freshman.checkin.vo.AdminOverviewStatisticsVO;
import com.freshman.checkin.vo.CollegeStatisticsVO;
import com.freshman.checkin.vo.IssuedItemStatisticsVO;
import com.freshman.checkin.vo.MaterialStatisticsVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
/**
 * 统计服务。提供管理员端首页和统计分析页所需的各种统计数据。所有方法均为只读操作，无需 @Transactional。
 */
public class StatisticsServiceImpl implements StatisticsService {

    private final StatisticsMapper statisticsMapper;

    public StatisticsServiceImpl(StatisticsMapper statisticsMapper) {
        this.statisticsMapper = statisticsMapper;
    }

    @Override
    public AdminOverviewStatisticsVO getAdminOverviewStatistics() {
        return statisticsMapper.selectAdminOverviewStatistics();
    }

    @Override
    public List<CollegeStatisticsVO> getCollegeStatistics() {
        return statisticsMapper.selectCollegeStatistics();
    }

    @Override
    public List<MaterialStatisticsVO> getMaterialStatistics() {
        return statisticsMapper.selectMaterialStatistics();
    }

    @Override
    public List<IssuedItemStatisticsVO> getIssuedItemStatistics() {
        return statisticsMapper.selectIssuedItemStatistics();
    }

    @Override
    public List<AbnormalStudentVO> getAbnormalStudents() {
        return statisticsMapper.selectAbnormalStudents();
    }
}
