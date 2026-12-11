package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.UserAddressDTO;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.entity.UserAddress;
import com.project.fashionstore.repositories.UserAddressRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.UserAddressResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserAddressServiceImplTest {

    @Mock
    private UserAddressRepository userAddressRepository;
    @Mock
    private UserRepository userRepository;

    private UserAddressServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new UserAddressServiceImpl(userAddressRepository, userRepository);
        user = User.builder()
                .id(7L)
                .fullName("Đoàn Tiến Đạt")
                .phoneNumber("0901234567")
                .address("Hà Nội")
                .build();
    }

    @Test
    void getAddresses_seedsFromUserProfileWhenEmpty() {
        when(userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(7L)).thenReturn(List.of());
        when(userAddressRepository.save(any(UserAddress.class))).thenAnswer(inv -> {
            UserAddress a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        List<UserAddressResponse> result = service.getAddresses(user);

        assertEquals(1, result.size());
        assertTrue(result.get(0).getIsDefault());
        assertEquals("Hà Nội", result.get(0).getAddressDetail());
    }

    @Test
    void createAddress_withDefaultClearsOldDefaultAndSyncsUser() {
        UserAddress oldDefault = UserAddress.builder()
                .id(1L)
                .user(user)
                .recipientName("Đạt")
                .phoneNumber("0901234567")
                .addressDetail("Địa chỉ cũ")
                .addressType("Nhà riêng")
                .isDefault(true)
                .build();
        when(userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(7L)).thenReturn(List.of(oldDefault));
        when(userAddressRepository.save(any(UserAddress.class))).thenAnswer(inv -> {
            UserAddress a = inv.getArgument(0);
            if (a.getId() == null) a.setId(2L);
            return a;
        });

        UserAddressDTO dto = UserAddressDTO.builder()
                .recipientName("Đoàn Tiến Đạt")
                .phoneNumber("0909888777")
                .addressDetail("Số 10 Nguyễn Trãi, Thanh Xuân, Hà Nội")
                .addressType("Văn phòng")
                .isDefault(true)
                .build();

        UserAddressResponse created = service.createAddress(user, dto);

        assertFalse(oldDefault.getIsDefault());
        assertTrue(created.getIsDefault());
        assertEquals("Văn phòng", created.getAddressType());
        assertEquals("Số 10 Nguyễn Trãi, Thanh Xuân, Hà Nội", user.getAddress());
        verify(userRepository).save(user);
    }

    @Test
    void deleteAddress_promotesNextDefaultAndSyncsUser() throws Exception {
        UserAddress def = UserAddress.builder()
                .id(1L).user(user).recipientName("Đạt").phoneNumber("0901234567")
                .addressDetail("Địa chỉ 1").addressType("Nhà riêng").isDefault(true).build();
        UserAddress second = UserAddress.builder()
                .id(2L).user(user).recipientName("Đạt").phoneNumber("0901234567")
                .addressDetail("Địa chỉ 2").addressType("Văn phòng").isDefault(false).build();

        when(userAddressRepository.findByIdAndUserId(1L, 7L)).thenReturn(Optional.of(def));
        when(userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(7L)).thenReturn(List.of(second));

        service.deleteAddress(user, 1L);

        verify(userAddressRepository).delete(def);
        assertTrue(second.getIsDefault());
        assertEquals("Địa chỉ 2", user.getAddress());
    }
}
