package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshman.checkin.entity.DormRoom;
import com.freshman.checkin.mapper.DormRoomMapper;
import com.freshman.checkin.service.DormRoomService;
import org.springframework.stereotype.Service;

@Service
public class DormRoomServiceImpl extends ServiceImpl<DormRoomMapper, DormRoom> implements DormRoomService {
}
