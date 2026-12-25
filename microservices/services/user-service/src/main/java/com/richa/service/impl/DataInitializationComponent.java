package com.richa.service.impl;


import com.richa.enums.UserRole;
import com.richa.model.User;
import com.richa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializationComponent implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeAdminUser();
    }

    private void initializeAdminUser(){
        String email="richadubey7071@gmail.com";
        String password="codewithricha";

        if(userRepository.findByEmail(email)==null){
            User adminUser=User
                    .builder()
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .fullName("richa")
                    .role(UserRole.ROLE_SYSTEM_ADMIN)
                    .build();

            User admin=userRepository.save(adminUser);
        }
    }
}
