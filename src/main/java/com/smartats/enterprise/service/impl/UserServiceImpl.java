package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.UserDTO;
import com.smartats.enterprise.entity.User;
import com.smartats.enterprise.entity.Candidate;
import com.smartats.enterprise.repository.UserRepository;
import com.smartats.enterprise.repository.CandidateRepository;
import com.smartats.enterprise.service.UserService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final CandidateRepository candidateRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserServiceImpl(
            UserRepository userRepository,
            CandidateRepository candidateRepository) {
        this.userRepository = userRepository;
        this.candidateRepository = candidateRepository;
    }

    @Override
    public UserDTO registerUser(UserDTO userDTO) {

        if (userRepository.existsByEmail(userDTO.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        if (userDTO.getRole() == null) {
            throw new IllegalArgumentException("Role is required");
        }

        User.Role role;

        try {
            role = User.Role.valueOf(
                    userDTO.getRole().trim().toUpperCase()
            );
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Invalid role. Use CANDIDATE or RECRUITER"
            );
        }

        if (role == User.Role.ADMIN) {
            throw new IllegalArgumentException(
                "Admin accounts cannot be created through public registration"
            );
        }

        User user = new User();
        user.setFullName(userDTO.getFullName());
        user.setEmail(userDTO.getEmail());
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        user.setRole(role);

        User savedUser = userRepository.save(user);

        if (role == User.Role.CANDIDATE) {
            Candidate candidate = new Candidate();
            candidate.setFullName(savedUser.getFullName());
            candidate.setEmail(savedUser.getEmail());
            candidate.setExperienceYears(0);
            candidateRepository.save(candidate);
        }

        return convertToDTO(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getUserByEmail(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );

        return convertToDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean loginUser(String email, String password) {

        return userRepository.findByEmail(email)
                .map(user -> passwordEncoder.matches(
                        password, user.getPassword()))
                .orElse(false);
    }

    private UserDTO convertToDTO(User user) {

        UserDTO dto = new UserDTO();
        dto.setId(user.getId());

        if (user.getRole() == User.Role.CANDIDATE) {
            candidateRepository.findByEmail(user.getEmail())
                    .ifPresent(candidate ->
                            dto.setCandidateId(candidate.getId()));
        }
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole().name());
        dto.setPassword(null);

        return dto;
    }
}
