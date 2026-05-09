package com.freshman.checkin.vo;

import com.freshman.checkin.entity.ClassInfo;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.DormBuilding;
import com.freshman.checkin.entity.DormRoom;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.entity.Major;
import com.freshman.checkin.entity.MaterialType;
import lombok.Data;

import java.util.List;

@Data
public class AdminBaseOptionsVO {

    private List<College> colleges;
    private List<Major> majors;
    private List<ClassInfo> classes;
    private List<DormBuilding> dormBuildings;
    private List<DormRoom> dormRooms;
    private List<MaterialType> materialTypes;
    private List<IssuedItemType> issuedItemTypes;
}
