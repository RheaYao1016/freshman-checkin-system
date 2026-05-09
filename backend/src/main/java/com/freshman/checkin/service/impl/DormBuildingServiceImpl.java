package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.DormBuilding;
import com.freshman.checkin.mapper.DormBuildingMapper;
import com.freshman.checkin.service.DormBuildingService;
import org.springframework.stereotype.Service;

@Service
public class DormBuildingServiceImpl extends ServiceImpl<DormBuildingMapper, DormBuilding> implements DormBuildingService {
}
