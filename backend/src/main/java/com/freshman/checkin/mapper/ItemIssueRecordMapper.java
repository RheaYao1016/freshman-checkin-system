package com.freshman.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ItemIssueRecordMapper extends BaseMapper<ItemIssueRecord> {

    List<StudentIssuedItemVO> selectStudentIssuedItemsByStudentId(@Param("studentId") Long studentId);

    int conditionalIssue(@Param("id") Long id,
                         @Param("itemIdentifier") String itemIdentifier,
                         @Param("issuerId") Long issuerId,
                         @Param("remark") String remark,
                         @Param("version") Integer version);
}
