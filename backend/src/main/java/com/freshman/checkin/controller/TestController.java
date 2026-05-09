package com.freshman.checkin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshman.checkin.common.Result;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.IssuedItemTypeService;
import com.freshman.checkin.service.MaterialTypeService;
import com.freshman.checkin.service.StudentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    private final StudentService studentService;
    private final MaterialTypeService materialTypeService;
    private final IssuedItemTypeService issuedItemTypeService;
    private final CheckinStatusService checkinStatusService;

    public TestController(StudentService studentService,
                          MaterialTypeService materialTypeService,
                          IssuedItemTypeService issuedItemTypeService,
                          CheckinStatusService checkinStatusService) {
        this.studentService = studentService;
        this.materialTypeService = materialTypeService;
        this.issuedItemTypeService = issuedItemTypeService;
        this.checkinStatusService = checkinStatusService;
    }

    @GetMapping("/ping")
    public Result<String> ping() {
        return Result.success("pong");
    }

    @GetMapping("/db")
    public Result<Map<String, Long>> db() {
        Map<String, Long> result = new HashMap<>();
        result.put("studentCount", studentService.count());
        result.put("materialTypeCount", materialTypeService.count());
        result.put("issuedItemTypeCount", issuedItemTypeService.count());
        result.put("checkinStatusCount", checkinStatusService.count());
        return Result.success(result);
    }

    @GetMapping("/students")
    public Result<List<Student>> students() {
        List<Student> students = studentService.list(new LambdaQueryWrapper<Student>().last("LIMIT 5"));
        return Result.success(students);
    }
}
