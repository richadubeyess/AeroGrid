package com.richa.service;



import com.richa.payload.dto.UserDTO;
import com.richa.payload.response.AuthResponse;

public interface AuthService {

    AuthResponse login(String email, String password) throws Exception;
    AuthResponse signup(UserDTO req) throws Exception;
}
