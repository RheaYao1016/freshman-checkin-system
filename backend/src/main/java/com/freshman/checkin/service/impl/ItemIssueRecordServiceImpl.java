package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.mapper.ItemIssueRecordMapper;
import com.freshman.checkin.service.ItemIssueRecordService;
import org.springframework.stereotype.Service;

@Service
public class ItemIssueRecordServiceImpl extends ServiceImpl<ItemIssueRecordMapper, ItemIssueRecord> implements ItemIssueRecordService {
}
