package com.project.fashionstore.services;

import com.project.fashionstore.dtos.UserAddressDTO;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.UserAddressResponse;

import java.util.List;

public interface UserAddressService {
    List<UserAddressResponse> getAddresses(User user);

    UserAddressResponse createAddress(User user, UserAddressDTO dto);

    UserAddressResponse updateAddress(User user, Long addressId, UserAddressDTO dto) throws Exception;

    UserAddressResponse setDefaultAddress(User user, Long addressId) throws Exception;

    void deleteAddress(User user, Long addressId) throws Exception;
}
