package com.freshman.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StudentMaterialMapper extends BaseMapper<StudentMaterial> {

    List<StudentMaterialVO> selectStudentMaterialsByStudentId(@Param("studentId") Long studentId);

    int conditionalReview(@Param("id") Long id,
                          @Param("reviewStatus") String reviewStatus,
                          @Param("reviewerId") Long reviewerId,
                          @Param("reviewComment") String reviewComment,
                          @Param("version") Integer version);
}
