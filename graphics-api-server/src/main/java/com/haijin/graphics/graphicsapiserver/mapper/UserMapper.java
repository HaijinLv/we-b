package com.haijin.graphics.graphicsapiserver.mapper;

import com.haijin.graphics.graphicsapiserver.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {

    User selectByUsername(String username);

    User selectById(Long id);

    int insertUser(User user);

    int updateUser(User user);

    int countByUsername(String username);
}
