package com.haijin.graphics.graphicsapiserver.mapper;

import com.haijin.graphics.graphicsapiserver.entity.UserFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserFileMapper {

    int insertFile(UserFile file);

    List<UserFile> selectByUserId(Long userId);

    List<UserFile> selectByUserIdAndTypes(@Param("userId") Long userId, @Param("types") List<String> types);

    UserFile selectById(Long id);

    int deleteById(Long id);
}
