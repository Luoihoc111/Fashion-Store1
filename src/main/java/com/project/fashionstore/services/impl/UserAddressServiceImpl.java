package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.UserAddressDTO;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.entity.UserAddress;
import com.project.fashionstore.repositories.UserAddressRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.UserAddressResponse;
import com.project.fashionstore.services.UserAddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserAddressServiceImpl implements UserAddressService {
    private final UserAddressRepository userAddressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    // Lay danh sach dia chi cua user dang dang nhap (luon uu tien dia chi mac dinh len dau)
    public List<UserAddressResponse> getAddresses(User user) {
        List<UserAddress> addresses = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        // Seed initial default address from the user's profile address when no saved addresses exist yet.
        // Lan dau mo so dia chi: neu chua co ban ghi nao thi tu lay user.getAddress() tao thanh dia chi mac dinh
        if (addresses.isEmpty() && user.getAddress() != null && !user.getAddress().trim().isEmpty()) {
            UserAddress seeded = UserAddress.builder()
                    .user(user)
                    .recipientName(user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName().trim() : "Khách hàng")
                    .phoneNumber(user.getPhoneNumber() != null ? user.getPhoneNumber().trim() : "")
                    .addressDetail(user.getAddress().trim())
                    .addressType("Nhà riêng")
                    .isDefault(true)
                    .build();
            addresses = List.of(userAddressRepository.save(seeded));
        }
        return addresses.stream().map(UserAddressResponse::from).toList();
    }

    @Override
    @Transactional
    // Them dia chi giao hang moi cho user
    public UserAddressResponse createAddress(User user, UserAddressDTO dto) {
        List<UserAddress> existing = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        // Neu chua co dia chi nao hoac user tick mac dinh thi dat dia chi moi nay lam mac dinh
        boolean makeDefault = Boolean.TRUE.equals(dto.getIsDefault()) || existing.isEmpty();

        if (makeDefault && !existing.isEmpty()) {
            // Tat co isDefault cua cac dia chi cu (goi clearDefaults() o UserAddressServiceImpl.java dong 135)
            clearDefaults(existing);
        }

        UserAddress entity = UserAddress.builder()
                .user(user)
                .recipientName(dto.getRecipientName().trim())
                .phoneNumber(dto.getPhoneNumber().trim())
                .addressDetail(dto.getAddressDetail().trim())
                .addressType(normalizeAddressType(dto.getAddressType())) // Goi normalizeAddressType() dong 154
                .isDefault(makeDefault)
                .build();

        UserAddress saved = userAddressRepository.save(entity);
        if (makeDefault) {
            // Dong bo dia chi mac dinh sang bang users (goi syncUserDefaultAddress() dong 144)
            syncUserDefaultAddress(user, saved.getAddressDetail());
        }
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
    // Cap nhat dia chi (Row-level Security: bat buoc kiem tra dung chu so huu userId)
    public UserAddressResponse updateAddress(User user, Long addressId, UserAddressDTO dto) throws Exception {
        // Tim theo cap (addressId, user.getId()) de chan user nay sua dia chi cua user khac
        UserAddress target = userAddressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy địa chỉ"));

        boolean makeDefault = Boolean.TRUE.equals(dto.getIsDefault());
        if (makeDefault) {
            List<UserAddress> all = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
            clearDefaults(all); // Goi clearDefaults() o UserAddressServiceImpl.java dong 135
        }

        target.setRecipientName(dto.getRecipientName().trim());
        target.setPhoneNumber(dto.getPhoneNumber().trim());
        target.setAddressDetail(dto.getAddressDetail().trim());
        target.setAddressType(normalizeAddressType(dto.getAddressType())); // Goi normalizeAddressType() dong 154
        if (makeDefault) {
            target.setIsDefault(true);
        }

        UserAddress saved = userAddressRepository.save(target);
        if (Boolean.TRUE.equals(saved.getIsDefault())) {
            syncUserDefaultAddress(user, saved.getAddressDetail()); // Goi syncUserDefaultAddress() dong 144
        }
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
    // Dat 1 dia chi cu the lam dia chi giao hang mac dinh
    public UserAddressResponse setDefaultAddress(User user, Long addressId) throws Exception {
        // Kiem tra dia chi thuoc dung user hien tai
        UserAddress target = userAddressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy địa chỉ"));

        List<UserAddress> all = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        clearDefaults(all); // Tat mac dinh cac dia chi khac (dong 135)
        target.setIsDefault(true);
        UserAddress saved = userAddressRepository.save(target);
        syncUserDefaultAddress(user, saved.getAddressDetail()); // Dong bo sang users.address (dong 144)
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
    // Xoa dia chi va tu dong chon dia chi khac lam mac dinh neu lo xoa cai mac dinh
    public void deleteAddress(User user, Long addressId) throws Exception {
        UserAddress target = userAddressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy địa chỉ"));

        boolean wasDefault = Boolean.TRUE.equals(target.getIsDefault());
        userAddressRepository.delete(target);

        if (wasDefault) {
            List<UserAddress> remaining = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
            if (!remaining.isEmpty()) {
                UserAddress nextDefault = remaining.get(0);
                nextDefault.setIsDefault(true);
                userAddressRepository.save(nextDefault);
                syncUserDefaultAddress(user, nextDefault.getAddressDetail()); // Goi syncUserDefaultAddress() dong 144
            } else {
                syncUserDefaultAddress(user, ""); // Goi syncUserDefaultAddress() dong 144
            }
        }
    }

    // Ha co isDefault = false cho tat ca dia chi trong danh sach
    private void clearDefaults(List<UserAddress> addresses) {
        for (UserAddress addr : addresses) {
            if (Boolean.TRUE.equals(addr.getIsDefault())) {
                addr.setIsDefault(false);
                userAddressRepository.save(addr);
            }
        }
    }

    private void syncUserDefaultAddress(User user, String detail) {
        String truncated = detail == null ? "" : detail.trim();
        if (truncated.length() > 200) {
            truncated = truncated.substring(0, 200);
        }
        user.setAddress(truncated);
        userRepository.save(user);
    }

    private String normalizeAddressType(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Nhà riêng";
        }
        return raw.trim();
    }
}
