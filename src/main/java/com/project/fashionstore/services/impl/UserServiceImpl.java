package com.project.fashionstore.services.impl;

import com.project.fashionstore.utils.JwtTokenUtils;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.dtos.UpdateUserDTO;
import com.project.fashionstore.dtos.UserDTO;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.repositories.RoleRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenUtils jwtTokenUtil;
    private final AuthenticationManager authenticationManager;
    private final LocalizationUtils localizationUtils;

    @Override
    // Tim kiem & phan trang danh sach tai khoan cho Admin
    public Page<User> getUsers(String keyword, Boolean active, Pageable pageable) {
        return userRepository.findAllUsers(keyword, active, pageable);
    }

    @Override
    @Transactional
    // Dang ky tai khoan moi (kiem tra trung SDT, ma hoa mat khau BCrypt, gan quyen mac dinh)
    public User createUser(UserDTO dto) {
        if (userRepository.existsByPhoneNumber(dto.getPhoneNumber())) {
            throw new AppException(ErrorCode.USER_EXISTED,
                    localizationUtils.getMessage("user.register.phone_exists"));
        }

        long userCount = userRepository.count();

        // Neu la tai khoan dau tien trong he thong thi cap ADMIN, nguoc lai mac dinh USER
        String roleName = (userCount == 0) ? "ADMIN" : "USER";

        Role userRole = roleRepository.findByName(roleName)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("role.error.not_found")));

        User newUser = User.builder()
                .fullName(dto.getFullName())
                .phoneNumber(dto.getPhoneNumber())
                .password(passwordEncoder.encode(dto.getPassword())) // Ma hoa mat khau bang BCryptPasswordEncoder (SecurityConfig.java dong 34)
                .address(dto.getAddress())
                .dateOfBirth(dto.getDateOfBirth())
                .active(true)
                .role(userRole)
                .roles(new java.util.HashSet<>(java.util.Set.of(userRole)))
                .build();

        return userRepository.save(newUser);
    }

    @Override
    // Dang nhap: kiem tra ton tai, kiem tra khoa, xac thuc BCrypt, sinh JWT token
    public String login(String phoneNumber, String password) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED,
                        localizationUtils.getMessage("user.login.wrong_phone_password")));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AppException(ErrorCode.USER_BLOCKED, localizationUtils.getMessage("user.login.user_is_locked"));
        }
        // Neu tk bi admin khoa

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(phoneNumber, password,
                user.getAuthorities());

        authenticationManager.authenticate(auth);
        // Spring lay mk dung BCryptPasswordEncoder so sanh voi may khau da ma khoa
        // trong MySQL

        try {
            // Sinh chuoi JWT (goi generateToken() o JwtTokenUtils.java dong 34)
            return jwtTokenUtil.generateToken(user);
        } catch (Exception e) {
            throw new AppException(ErrorCode.INTERNAL_ERROR,
                    localizationUtils.getMessage("auth.error.token_generation_failed"));
        }
        // khop thi sinh ra token
    }

    @Override
    // Kiem tra mat khau hien tai co khop trong DB khong (dung khi doi mat khau)
    public boolean verifyPassword(String phoneNumber, String password) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("user.error.not_found")));
        return passwordEncoder.matches(password, user.getPassword());
    }

    @Override
    @Transactional
    // Cap nhat thong tin ca nhan hoac doi mat khau cho User
    public User updateUser(Long userId, UpdateUserDTO updatedUserDTO) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("user.error.not_found")));

        String newPhone = updatedUserDTO.getPhoneNumber();

        if (newPhone != null && !newPhone.equals(user.getPhoneNumber())) {
            if (userRepository.existsByPhoneNumber(newPhone)) {
                throw new AppException(ErrorCode.USER_EXISTED,
                        localizationUtils.getMessage("user.register.phone_exists"));
            }
            user.setPhoneNumber(newPhone);
        }

        if (updatedUserDTO.getFullName() != null)
            user.setFullName(updatedUserDTO.getFullName());
        if (updatedUserDTO.getAddress() != null)
            user.setAddress(updatedUserDTO.getAddress());
        if (updatedUserDTO.getDateOfBirth() != null)
            user.setDateOfBirth(updatedUserDTO.getDateOfBirth());

        if (updatedUserDTO.getPassword() != null && !updatedUserDTO.getPassword().isEmpty()) {
            if (!updatedUserDTO.getPassword().equals(updatedUserDTO.getRetypePassword())) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("user.verify_password.failed"));
            }
            user.setPassword(passwordEncoder.encode(updatedUserDTO.getPassword()));
        }

        return userRepository.save(user);
    }

    @Override
    @Transactional
    // Khoa hoac mo khoa tai khoan User
    public User blockOrEnable(Long userId, Boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("user.error.not_found")));
        user.setActive(active);
        return userRepository.save(user);
    }

    @Override
    // Giai ma JWT token de lay ra doi tuong User tu DB
    public User getUserDetailsFromToken(String token) {
        // Kiem tra het han (goi isTokenExpired() o JwtTokenUtils.java dong 88)
        if (jwtTokenUtil.isTokenExpired(token)) {
            throw new AppException(ErrorCode.UNAUTHORIZED, localizationUtils.getMessage("auth.error.token_expired"));
        }
        // Rut so dien thoai (goi extractPhoneNumber() o JwtTokenUtils.java dong 94)
        String phone = jwtTokenUtil.extractPhoneNumber(token);
        return userRepository.findByPhoneNumber(phone)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("user.error.not_found")));
    }
}