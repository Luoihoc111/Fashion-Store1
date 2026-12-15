package com.project.fashionstore.controllers;

import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.utils.JwtTokenUtils;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.LoginResponse;
import com.project.fashionstore.base.PageResponse;
import com.project.fashionstore.responses.RegisterResponse;
import com.project.fashionstore.responses.UserAddressResponse;
import com.project.fashionstore.responses.UserResponse;
import com.project.fashionstore.services.UserAddressService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.services.impl.TokenServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import com.project.fashionstore.dtos.*;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final UserAddressService userAddressService;
    private final LocalizationUtils localizationUtils;
    private final JwtTokenUtils jwtTokenUtils;
    private final UserDetailsService userDetailsService;
    private final TokenServiceImpl tokenService;

    // Dang ky tai khoan moi (@Valid + BindingResult tu dong bat loi nhap lieu trong UserDTO)
    @PostMapping("/register")
    @Transactional
    public ResponseEntity<RegisterResponse> createUser(
            @Valid @RequestBody UserDTO userDTO,
            BindingResult result) {
        RegisterResponse response = new RegisterResponse();
        if (result.hasErrors()) {
            List<String> errors = result.getFieldErrors()
                    .stream()
                    .map(FieldError::getDefaultMessage)
                    .toList();
            response.setMessage(errors.toString());
            return ResponseEntity.badRequest().body(response);

        }

        if (!userDTO.getPassword().equals(userDTO.getRetypePassword())) {
            response.setMessage(localizationUtils.getMessage("user.register.password_not_match"));
            return ResponseEntity.badRequest().body(response);

        }

        // Goi ham createUser() o UserServiceImpl.java (dong 43)
        User user = userService.createUser(userDTO);
        response.setUser(UserResponse.fromUser(user));
        response.setMessage(localizationUtils.getMessage("user.register.success"));
        return ResponseEntity.ok(response);

    }

    // Dang nhap: kiem tra mat khau, sinh JWT, luu vao bang tokens va tra ve cho FE
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(

            @Valid @RequestBody UserLoginDTO userLoginDTO,
            // RequestBody doc JSon tu FE do tu dong vao UserLoginDTO
            HttpServletRequest request) {
        // goi xuong tang service (UserServiceImpl.java dong 75)
        String token = userService.login(
                userLoginDTO.getPhoneNumber(),
                userLoginDTO.getPassword());

        // Goi extractPhoneNumber() o JwtTokenUtils.java (dong 94)
        String phone = jwtTokenUtils.extractPhoneNumber(token);
        User user = (User) userDetailsService.loadUserByUsername(phone);

        String userAgent = request.getHeader("User-Agent");
        boolean isMobile = userAgent != null && userAgent.toLowerCase().contains("mobile");
        // Lấy user ra, kiểm tra User-Agent xem có phải điện thoại (mobile) không
        // lưu bản ghi token vừa cấp vào bảng tokens trong MySQL (goi addToken() o TokenServiceImpl.java dong 36)
        tokenService.addToken(user, token, isMobile);

        return ResponseEntity.ok(LoginResponse.builder()
                .message(localizationUtils.getMessage("user.login.success"))
                .token(token)
                .nameuser(user.getFullName())
                .userid(user.getId())
                .phonenumber(phone)
                .address(user.getAddress())
                .dateOfBirth(user.getDateOfBirth())
                .build());
        // dong goi r tra ve cho FE
    }

    @PostMapping("/user/verify-password")
    public ResponseEntity<LoginResponse> verifyPassword(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestParam(name = "password") String password,
            @RequestParam(name = "phoneNumber") String phoneNumber) {
        try {
            boolean isValid = userService.verifyPassword(phoneNumber, password);

            if (isValid) {
                return ResponseEntity.ok(
                        LoginResponse.builder()
                                .message(localizationUtils.getMessage("user.verify_password.success"))
                                .build());
            } else {
                return ResponseEntity.badRequest()
                        .body(LoginResponse.builder()
                                .message(localizationUtils.getMessage("user.verify_password.failed"))
                                .build());
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(LoginResponse.builder()
                            .message(localizationUtils.getMessage(
                                    "user.register.password_not_match",
                                    e.getMessage()))
                            .build());

        }
    }

    // Lay thong tin chi tiet cua chinh user dang dang nhap qua JWT token trong header Authorization
    @GetMapping("/user/detail-self")
    public ResponseEntity<UserResponse> getUserDetailsSelf(
            @RequestHeader("Authorization") String authorizationHeader) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            return ResponseEntity.ok(UserResponse.fromUser(user));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Admin tim kiem va phan trang danh sach tat ca nguoi dung (can quyen USER_MANAGE)
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @GetMapping("/admin/get-all-user")
    public ResponseEntity<PageResponse<UserResponse>> getAllUser(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        Pageable pageable = PageRequest.of(
                page,
                limit,
                Sort.by("fullName").ascending());

        // Goi getUsers() o UserServiceImpl.java (dong 36)
        Page<User> userPage = userService.getUsers(keyword, active, pageable);
        Page<UserResponse> responsePage = userPage.map(UserResponse::fromUser);

        return ResponseEntity.ok(PageResponse.of(responsePage));
    }

    // Nguoi dung tu cap nhat thong tin ca nhan cua minh (bat buoc trung userId trong token)
    @PatchMapping("/user/details/{userId}")
    public ResponseEntity<UserResponse> updateUserDetails(
            @PathVariable Long userId,
            @RequestBody UpdateUserDTO updatedUserDTO,
            @RequestHeader("Authorization") String authorizationHeader) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            if (!user.getId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            User updatedUser = userService.updateUser(userId, updatedUserDTO); // Goi updateUser() o UserServiceImpl.java (dong 113)
            return ResponseEntity.ok(UserResponse.fromUser(updatedUser));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Admin khoa hoac mo khoa tai khoan nguoi dung (can quyen USER_MANAGE)
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @PutMapping("/admin/block/{userId}/{active}")
    public ResponseEntity<UserResponse> blockUser(
            @PathVariable Long userId,
            @PathVariable int active) {
        try {
            User user = userService.blockOrEnable(userId, active > 0); // Goi blockOrEnable() o UserServiceImpl.java (dong 149)
            return ResponseEntity.ok(UserResponse.fromUser(user));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Lay danh sach so dia chi giao hang cua user dang dang nhap
    @GetMapping("/user/addresses")
    public ResponseEntity<List<UserAddressResponse>> getMyAddresses(
            @RequestHeader("Authorization") String authorizationHeader) {
        try {
            User user = extractUser(authorizationHeader); // Goi extractUser() o UserController.java (dong 312)
            return ResponseEntity.ok(userAddressService.getAddresses(user)); // Goi getAddresses() o UserAddressServiceImpl.java (dong 25)
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Co 5 api dia chi
    // 5 api nay k nhan userId tu body/param cua FE goi ham ExactUser(cuoi code) de
    // cat bearrer lay tu JWT tu do tim ra user trong DB roi moi truyen vao
    // userAddress Service
    // tu JWT
    @PostMapping("/user/addresses")
    public ResponseEntity<?> createMyAddress(
            @Valid @RequestBody UserAddressDTO dto,
            BindingResult result,
            @RequestHeader("Authorization") String authorizationHeader) {
        if (result.hasErrors()) {
            List<String> errors = result.getFieldErrors().stream()
                    .map(FieldError::getDefaultMessage)
                    .toList();
            return ResponseEntity.badRequest().body(ResponseObject.builder()
                    .status(HttpStatus.BAD_REQUEST)
                    .message(String.join("; ", errors))
                    .build());
        }
        try {
            User user = extractUser(authorizationHeader); // Goi extractUser() o UserController.java (dong 312)
            return ResponseEntity.ok(userAddressService.createAddress(user, dto)); // Goi createAddress() o UserAddressServiceImpl.java (dong 46)
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Cap nhat 1 dia chi giao hang cu the (neu du lieu sai thi BindingResult tra 400 Bad Request)
    @PutMapping("/user/addresses/{addressId}")
    public ResponseEntity<?> updateMyAddress(
            @PathVariable Long addressId,
            @Valid @RequestBody UserAddressDTO dto,
            BindingResult result,
            @RequestHeader("Authorization") String authorizationHeader) {
        if (result.hasErrors()) {
            List<String> errors = result.getFieldErrors().stream()
                    .map(FieldError::getDefaultMessage)
                    .toList();
            return ResponseEntity.badRequest().body(ResponseObject.builder()
                    .status(HttpStatus.BAD_REQUEST)
                    .message(String.join("; ", errors))
                    .build());
        }
        try {
            User user = extractUser(authorizationHeader); // Goi extractUser() o UserController.java (dong 312)
            return ResponseEntity.ok(userAddressService.updateAddress(user, addressId, dto)); // Goi updateAddress() o UserAddressServiceImpl.java (dong 76)
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseObject.builder()
                    .status(HttpStatus.BAD_REQUEST)
                    .message(e.getMessage())
                    .build());
        }
    }

    // Dat 1 dia chi lam dia chi mac dinh
    @PatchMapping("/user/addresses/{addressId}/default")
    public ResponseEntity<?> setDefaultAddress(
            @PathVariable Long addressId,
            @RequestHeader("Authorization") String authorizationHeader) {
        try {
            User user = extractUser(authorizationHeader); // Goi extractUser() o UserController.java (dong 312)
            return ResponseEntity.ok(userAddressService.setDefaultAddress(user, addressId)); // Goi setDefaultAddress() o UserAddressServiceImpl.java (dong 105)
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseObject.builder()
                    .status(HttpStatus.BAD_REQUEST)
                    .message(e.getMessage())
                    .build());
        }
    }

    // Xoa 1 dia chi khoi so dia chi cua user dang dang nhap
    @DeleteMapping("/user/addresses/{addressId}")
    public ResponseEntity<?> deleteMyAddress(
            @PathVariable Long addressId,
            @RequestHeader("Authorization") String authorizationHeader) {
        try {
            User user = extractUser(authorizationHeader); // Goi extractUser() o UserController.java (dong 312)
            userAddressService.deleteAddress(user, addressId); // Goi deleteAddress() o UserAddressServiceImpl.java (dong 121)
            return ResponseEntity.ok(ResponseObject.builder()
                    .status(HttpStatus.OK)
                    .message("Đã xóa địa chỉ")
                    .build());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseObject.builder()
                    .status(HttpStatus.BAD_REQUEST)
                    .message(e.getMessage())
                    .build());
        }
    }

    // Ham dung chung: cat bo "Bearer " o dau header Authorization roi lay User tu DB theo JWT
    private User extractUser(String authorizationHeader) throws Exception {
        String extractedToken = authorizationHeader.substring(7);
        return userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)
    }
}