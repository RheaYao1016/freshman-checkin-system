package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.ImportBatch;
import com.freshman.checkin.mapper.ImportBatchMapper;
import com.freshman.checkin.service.ImportBatchService;
import org.springframework.stereotype.Service;

@Service
public class ImportBatchServiceImpl extends ServiceImpl<ImportBatchMapper, ImportBatch> implements ImportBatchService {
}
