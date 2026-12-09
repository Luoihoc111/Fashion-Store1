package com.project.fashionstore.services;

import com.project.fashionstore.dtos.UpdateUserDTO;
import com.project.fashionstore.dtos.UserDTO;
import com.project.fashionstore.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    User createUser(UserDTO userDTO);

    String login(String phoneNumber, String password);

    boolean verifyPassword(String phoneNumber, String password);

    User getUserDetailsFromToken(String token);

    Page<User> getUsers(String keyword, Boolean active, Pageable pageable);

    User updateUser(Long userId, UpdateUserDTO updatedUserDTO);

    User blockOrEnable(Long userId, Boolean active);
}