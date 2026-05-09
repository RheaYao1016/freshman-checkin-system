package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.mapper.CheckinStatusMapper;
import com.freshman.checkin.service.CheckinStatusService;
import org.springframework.stereotype.Service;

@Service
public class CheckinStatusServiceImpl extends ServiceImpl<CheckinStatusMapper, CheckinStatus> implements CheckinStatusService {
}
