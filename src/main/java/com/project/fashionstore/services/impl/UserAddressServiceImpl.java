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
    public List<UserAddressResponse> getAddresses(User user) {
        List<UserAddress> addresses = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        // Seed initial default address from the user's profile address when no saved addresses exist yet.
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
    public UserAddressResponse createAddress(User user, UserAddressDTO dto) {
        List<UserAddress> existing = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        boolean makeDefault = Boolean.TRUE.equals(dto.getIsDefault()) || existing.isEmpty();

        if (makeDefault && !existing.isEmpty()) {
            clearDefaults(existing);
        }

        UserAddress entity = UserAddress.builder()
                .user(user)
                .recipientName(dto.getRecipientName().trim())
                .phoneNumber(dto.getPhoneNumber().trim())
                .addressDetail(dto.getAddressDetail().trim())
                .addressType(normalizeAddressType(dto.getAddressType()))
                .isDefault(makeDefault)
                .build();

        UserAddress saved = userAddressRepository.save(entity);
        if (makeDefault) {
            syncUserDefaultAddress(user, saved.getAddressDetail());
        }
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
    public UserAddressResponse updateAddress(User user, Long addressId, UserAddressDTO dto) throws Exception {
        UserAddress target = userAddressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy địa chỉ"));

        boolean makeDefault = Boolean.TRUE.equals(dto.getIsDefault());
        if (makeDefault) {
            List<UserAddress> all = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
            clearDefaults(all);
        }

        target.setRecipientName(dto.getRecipientName().trim());
        target.setPhoneNumber(dto.getPhoneNumber().trim());
        target.setAddressDetail(dto.getAddressDetail().trim());
        target.setAddressType(normalizeAddressType(dto.getAddressType()));
        if (makeDefault) {
            target.setIsDefault(true);
        }

        UserAddress saved = userAddressRepository.save(target);
        if (Boolean.TRUE.equals(saved.getIsDefault())) {
            syncUserDefaultAddress(user, saved.getAddressDetail());
        }
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
    public UserAddressResponse setDefaultAddress(User user, Long addressId) throws Exception {
        UserAddress target = userAddressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy địa chỉ"));

        List<UserAddress> all = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());
        clearDefaults(all);
        target.setIsDefault(true);
        UserAddress saved = userAddressRepository.save(target);
        syncUserDefaultAddress(user, saved.getAddressDetail());
        return UserAddressResponse.from(saved);
    }

    @Override
    @Transactional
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
                syncUserDefaultAddress(user, nextDefault.getAddressDetail());
            } else {
                syncUserDefaultAddress(user, "");
            }
        }
    }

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
