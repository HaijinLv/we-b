package com.haijin.graphics.graphicsapiserver.mapper;

import com.haijin.graphics.graphicsapiserver.entity.HelpVideo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface HelpVideoMapper {

    int insertVideo(HelpVideo video);

    List<HelpVideo> selectAll();

    HelpVideo selectById(Long id);

    int deleteById(Long id);
}
