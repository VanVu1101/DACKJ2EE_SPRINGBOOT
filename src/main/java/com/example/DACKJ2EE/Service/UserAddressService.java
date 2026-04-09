package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Model.UserAddress;
import com.example.DACKJ2EE.Repository.UserAddressRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserAddressService {

    private final UserAddressRepository userAddressRepository;
    private final UserRepository userRepository;

    public UserAddressService(UserAddressRepository userAddressRepository, UserRepository userRepository) {
        this.userAddressRepository = userAddressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserAddress> findByUsername(String username) {
        return userAddressRepository.findByUser_UsernameOrderByIsDefaultDescIdDesc(username);
    }

    @Transactional(readOnly = true)
    public Optional<UserAddress> findDefaultAddress(String username) {
        return userAddressRepository.findFirstByUser_UsernameAndIsDefaultTrue(username);
    }

    @Transactional
    public void addAddress(String username, String recipientName, String phone, String addressLine, boolean setDefault) {
        User user = userRepository.findByUsername(username).orElseThrow();
        if (setDefault) {
            clearDefault(username);
        }

        UserAddress address = new UserAddress();
        address.setUser(user);
        address.setRecipientName(recipientName);
        address.setPhone(phone);
        address.setAddressLine(addressLine);
        address.setDefault(setDefault || findByUsername(username).isEmpty());

        userAddressRepository.save(address);
        if (address.isDefault()) {
            user.setAddress(address.getAddressLine());
            userRepository.save(user);
        }
    }

    @Transactional
    public boolean updateAddress(String username, Long addressId, String recipientName, String phone, String addressLine, boolean setDefault) {
        UserAddress address = userAddressRepository.findByIdAndUser_Username(addressId, username).orElse(null);
        if (address == null) {
            return false;
        }

        address.setRecipientName(recipientName);
        address.setPhone(phone);
        address.setAddressLine(addressLine);

        if (setDefault) {
            clearDefault(username);
            address.setDefault(true);
            User user = userRepository.findByUsername(username).orElseThrow();
            user.setAddress(addressLine);
            userRepository.save(user);
        }

        userAddressRepository.save(address);
        return true;
    }

    @Transactional
    public boolean setDefault(String username, Long addressId) {
        UserAddress address = userAddressRepository.findByIdAndUser_Username(addressId, username).orElse(null);
        if (address == null) {
            return false;
        }

        clearDefault(username);
        address.setDefault(true);
        userAddressRepository.save(address);

        User user = userRepository.findByUsername(username).orElseThrow();
        user.setAddress(address.getAddressLine());
        userRepository.save(user);
        return true;
    }

    @Transactional
    public boolean deleteAddress(String username, Long addressId) {
        UserAddress address = userAddressRepository.findByIdAndUser_Username(addressId, username).orElse(null);
        if (address == null) {
            return false;
        }

        boolean wasDefault = address.isDefault();
        userAddressRepository.delete(address);

        if (wasDefault) {
            List<UserAddress> remaining = findByUsername(username);
            User user = userRepository.findByUsername(username).orElseThrow();
            if (!remaining.isEmpty()) {
                UserAddress first = remaining.get(0);
                first.setDefault(true);
                userAddressRepository.save(first);
                user.setAddress(first.getAddressLine());
            } else {
                user.setAddress(null);
            }
            userRepository.save(user);
        }

        return true;
    }

    private void clearDefault(String username) {
        List<UserAddress> addresses = findByUsername(username);
        for (UserAddress address : addresses) {
            if (address.isDefault()) {
                address.setDefault(false);
                userAddressRepository.save(address);
            }
        }
    }
}

