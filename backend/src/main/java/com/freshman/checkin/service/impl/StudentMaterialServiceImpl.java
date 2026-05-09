package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.mapper.StudentMaterialMapper;
import com.freshman.checkin.service.StudentMaterialService;
import org.springframework.stereotype.Service;

@Service
public class StudentMaterialServiceImpl extends ServiceImpl<StudentMaterialMapper, StudentMaterial> implements StudentMaterialService {
}
