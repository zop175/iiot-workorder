package com.wzut.iiot;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 工业设备运维工单管理系统 —— 启动类
 */
@SpringBootApplication
@MapperScan("com.wzut.iiot.mapper")
public class IiotWorkOrderApplication {
    public static void main(String[] args) {
        SpringApplication.run(IiotWorkOrderApplication.class, args);
    }
}
