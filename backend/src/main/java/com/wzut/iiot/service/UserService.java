package com.wzut.iiot.service;

import com.wzut.iiot.common.PageVO;
import com.wzut.iiot.dto.UserCreateDTO;
import com.wzut.iiot.dto.UserUpdateDTO;
import com.wzut.iiot.vo.UserVO;
import java.util.List;

public interface UserService {
    PageVO<UserVO> page(long pageNum, long pageSize, String keyword, Integer enabled);
    UserVO get(Long id);
    Long create(UserCreateDTO dto);
    void update(Long id, UserUpdateDTO dto);
    void delete(Long id);
    void assignRoles(Long id, List<Long> roleIds);
}
