#!/bin/bash
set -e

python3 <<'PY'
from pathlib import Path

dto = Path("src/main/java/com/smartats/enterprise/dto/UserDTO.java")
s = dto.read_text()

if "private String token;" not in s:
    s = s.replace("    private String role;", "    private String role;\n    private String token;")

if "getToken()" not in s:
    s = s.replace(
        "    public void setRole(String role) { this.role = role; }",
        """    public void setRole(String role) { this.role = role; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }"""
    )

dto.write_text(s)

controller = Path("src/main/java/com/smartats/enterprise/controller/UserController.java")

controller.write_text("""package com.smartats.enterprise.controller;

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
""")

service = Path("src/main/java/com/smartats/enterprise/service/impl/UserServiceImpl.java")
s = service.read_text()

old = """        User user = new User();
        user.setFullName(userDTO.getFullName());"""

new = """        if (role == User.Role.ADMIN) {
            throw new IllegalArgumentException(
                "Admin accounts cannot be created through public registration"
            );
        }

        User user = new User();
        user.setFullName(userDTO.getFullName());"""

if old not in s:
    raise SystemExit("Registration insertion point not found. Service was not changed.")

s = s.replace(old, new, 1)
s = s.replace(
    "Invalid role. Use CANDIDATE, RECRUITER or ADMIN",
    "Invalid role. Use CANDIDATE or RECRUITER"
)

service.write_text(s)

print("UserDTO updated")
print("JWT login controller updated")
print("Public ADMIN registration blocked")
PY

echo "Checking backend compilation..."
./mvnw -q -DskipTests compile

echo "SUCCESS: JWT login integration compiled."
