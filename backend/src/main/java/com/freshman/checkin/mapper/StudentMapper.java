package com.freshman.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.freshman.checkin.dto.AdminStudentQueryDTO;
import com.freshman.checkin.dto.CounselorStudentQueryDTO;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.vo.AdminStudentListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {

    List<AdminStudentListVO> selectAdminStudentPage(Page<AdminStudentListVO> page, @Param("query") AdminStudentQueryDTO query);

    List<AdminStudentListVO> selectAdminStudentExportList(@Param("query") AdminStudentQueryDTO query);

    List<AdminStudentListVO> selectCounselorStudentPage(Page<AdminStudentListVO> page,
                                                        @Param("query") CounselorStudentQueryDTO query,
                                                        @Param("classIds") List<Long> classIds);

    List<AdminStudentListVO> selectCounselorStudentExportList(@Param("query") CounselorStudentQueryDTO query,
                                                              @Param("classIds") List<Long> classIds);
}
