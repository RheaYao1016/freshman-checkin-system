package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.ImportErrorRecord;
import com.freshman.checkin.mapper.ImportErrorRecordMapper;
import com.freshman.checkin.service.ImportErrorRecordService;
import org.springframework.stereotype.Service;

@Service
public class ImportErrorRecordServiceImpl extends ServiceImpl<ImportErrorRecordMapper, ImportErrorRecord> implements ImportErrorRecordService {
}
