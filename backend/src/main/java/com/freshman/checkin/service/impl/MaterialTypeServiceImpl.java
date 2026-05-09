package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.MaterialType;
import com.freshman.checkin.mapper.MaterialTypeMapper;
import com.freshman.checkin.service.MaterialTypeService;
import org.springframework.stereotype.Service;

@Service
public class MaterialTypeServiceImpl extends ServiceImpl<MaterialTypeMapper, MaterialType> implements MaterialTypeService {
}
