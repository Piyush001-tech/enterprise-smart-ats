package com.smartats.enterprise.controller;

import com.smartats.enterprise.dto.UserDTO;
import com.smartats.enterprise.security.JwtService;
import com.smartats.enterprise.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserDTO> registerUser(@RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(userService.registerUser(userDTO));
    }

    @GetMapping("/email-exists")
    public ResponseEntity<Boolean> emailExists(@RequestParam String email) {
        return ResponseEntity.ok(userService.emailExists(email));
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody UserDTO userDTO) {
        boolean success = userService.loginUser(
            userDTO.getEmail(), userDTO.getPassword()
        );

        if (!success) {
            return ResponseEntity.status(401).body(false);
        }

        UserDTO user = userService.getUserByEmail(userDTO.getEmail());

        user.setToken(jwtService.generateToken(
            user.getId(), user.getEmail(), user.getRole()
        ));

        user.setPassword(null);
        return ResponseEntity.ok(user);
    }
}
