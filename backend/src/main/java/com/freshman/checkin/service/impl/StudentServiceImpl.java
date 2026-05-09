package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.mapper.StudentMapper;
import com.freshman.checkin.service.StudentService;
import org.springframework.stereotype.Service;

@Service
public class StudentServiceImpl extends ServiceImpl<StudentMapper, Student> implements StudentService {
}
