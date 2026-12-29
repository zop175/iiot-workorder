package com.wzut.iiot.service;

import com.wzut.iiot.dto.LoginDTO;
import com.wzut.iiot.dto.RegisterDTO;
import com.wzut.iiot.vo.LoginVO;
import com.wzut.iiot.vo.MeVO;

public interface AuthService {
    Long register(RegisterDTO dto);
    LoginVO login(LoginDTO dto);
    void logout(String token);
    MeVO me();
}
