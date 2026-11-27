package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.UserDTO;

public interface UserService {

    UserDTO registerUser(UserDTO userDTO);

    UserDTO getUserByEmail(String email);

    boolean emailExists(String email);

    boolean loginUser(String email, String password);
}
