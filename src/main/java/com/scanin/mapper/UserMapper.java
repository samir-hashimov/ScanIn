package com.scanin.mapper;

import com.scanin.dao.entity.User;
import com.scanin.dto.response.UserResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);

}
