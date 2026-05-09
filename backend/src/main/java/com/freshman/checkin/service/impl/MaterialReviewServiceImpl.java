package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.MaterialReview;
import com.freshman.checkin.mapper.MaterialReviewMapper;
import com.freshman.checkin.service.MaterialReviewService;
import org.springframework.stereotype.Service;

@Service
public class MaterialReviewServiceImpl extends ServiceImpl<MaterialReviewMapper, MaterialReview> implements MaterialReviewService {
}
