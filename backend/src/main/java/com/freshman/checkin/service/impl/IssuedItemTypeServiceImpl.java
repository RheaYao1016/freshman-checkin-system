package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.mapper.IssuedItemTypeMapper;
import com.freshman.checkin.service.IssuedItemTypeService;
import org.springframework.stereotype.Service;

@Service
public class IssuedItemTypeServiceImpl extends ServiceImpl<IssuedItemTypeMapper, IssuedItemType> implements IssuedItemTypeService {
}
