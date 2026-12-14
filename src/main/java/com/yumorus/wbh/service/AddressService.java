package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.AddressForm;
import com.yumorus.wbh.entity.Address;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.AddressRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Quan ly nhieu dia chi nhan hang cua User. Dia chi dau tien tu dong la mac dinh. */
@Service
@RequiredArgsConstructor
public class AddressService {

    public static final int MAX_ADDRESSES = 10;

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<Address> list(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Address get(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ"));
    }

    /** Dia chi mac dinh (dung cho trang Checkout). */
    @Transactional(readOnly = true)
    public Optional<Address> getDefault(Long userId) {
        return addressRepository.findFirstByUserIdAndDefaultAddressTrue(userId);
    }

    @Transactional
    public Address create(Long userId, AddressForm form) {
        long count = addressRepository.countByUserId(userId);
        if (count >= MAX_ADDRESSES) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Bạn chỉ được lưu tối đa " + MAX_ADDRESSES + " địa chỉ");
        }
        boolean makeDefault = form.isDefaultAddress() || count == 0;
        if (makeDefault) {
            addressRepository.clearDefault(userId);
        }
        Address address = new Address();
        address.setUser(userRepository.getReferenceById(userId));
        apply(address, form);
        address.setDefaultAddress(makeDefault);
        return addressRepository.save(address);
    }

    @Transactional
    public Address update(Long userId, Long addressId, AddressForm form) {
        Address address = get(userId, addressId);
        apply(address, form);
        if (form.isDefaultAddress() && !address.isDefaultAddress()) {
            addressRepository.clearDefault(userId);
            address.setDefaultAddress(true);
        }
        return addressRepository.save(address);
    }

    @Transactional
    public void setDefault(Long userId, Long addressId) {
        Address address = get(userId, addressId);
        addressRepository.clearDefault(userId);
        address.setDefaultAddress(true);
        addressRepository.save(address);
    }

    @Transactional
    public void delete(Long userId, Long addressId) {
        Address address = get(userId, addressId);
        boolean wasDefault = address.isDefaultAddress();
        addressRepository.delete(address);
        addressRepository.flush();
        if (wasDefault) {
            addressRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).ifPresent(next -> {
                next.setDefaultAddress(true);
                addressRepository.save(next);
            });
        }
    }

    private static void apply(Address a, AddressForm f) {
        a.setReceiverName(f.getReceiverName().trim());
        a.setPhone(f.getPhone().trim());
        a.setProvince(f.getProvince().trim());
        a.setDistrict(f.getDistrict().trim());
        a.setWard(f.getWard().trim());
        a.setDetailAddress(f.getDetailAddress().trim());
    }
}
