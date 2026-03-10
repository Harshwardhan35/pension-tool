//AuthService defines methods for user registration, login, and profile update operations.
package com.pension.pension_Tool.service;
import com.pension.pension_Tool.dto.UserDTO;

public interface AuthService {
    String register(UserDTO userDTO);
    String login(UserDTO userDTO);
    String updateProfile(String email, UserDTO userDTO);
}

