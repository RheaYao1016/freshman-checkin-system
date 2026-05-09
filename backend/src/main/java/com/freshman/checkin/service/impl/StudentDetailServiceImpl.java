package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.mapper.StudentDetailMapper;
import com.freshman.checkin.service.StudentDetailService;
import org.springframework.stereotype.Service;

@Service
public class StudentDetailServiceImpl extends ServiceImpl<StudentDetailMapper, StudentDetail> implements StudentDetailService {
}
