package com.multimart.service;

import com.multimart.dto.AddressForm;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Address;
import com.multimart.model.User;
import com.multimart.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    @Transactional(readOnly = true)
    public List<Address> listFor(User user) {
        return addressRepository.findByUserOrderByDefaultAddressDescIdDesc(user);
    }

    @Transactional(readOnly = true)
    public Address get(Long id, User user) {
        return addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy địa chỉ"));
    }

    @Transactional(readOnly = true)
    public Optional<Address> getDefault(User user) {
        return addressRepository.findFirstByUserAndDefaultAddressTrue(user);
    }

    public AddressForm toForm(Address a) {
        AddressForm f = new AddressForm();
        f.setId(a.getId());
        f.setRecipientName(a.getRecipientName());
        f.setPhone(a.getPhone());
        f.setProvince(a.getProvince());
        f.setWard(a.getWard());
        f.setDetail(a.getDetail());
        f.setDefaultAddress(a.isDefaultAddress());
        return f;
    }

    @Transactional
    public Address save(User user, AddressForm form) {
        Address a = form.getId() == null ? new Address() : get(form.getId(), user);
        a.setUser(user);
        a.setRecipientName(form.getRecipientName().trim());
        a.setPhone(form.getPhone().trim());
        a.setProvince(form.getProvince().trim());
        a.setWard(form.getWard().trim());
        a.setDetail(form.getDetail().trim());
        boolean first = addressRepository.countByUser(user) == 0;
        if (form.isDefaultAddress() || first) {
            addressRepository.clearDefault(user);
            a.setDefaultAddress(true);
        } else if (a.getId() == null) {
            a.setDefaultAddress(false);
        }
        return addressRepository.save(a);
    }

    @Transactional
    public void setDefault(Long id, User user) {
        Address a = get(id, user);
        addressRepository.clearDefault(user);
        a.setDefaultAddress(true);
        addressRepository.save(a);
    }

    @Transactional
    public void delete(Long id, User user) {
        Address a = get(id, user);
        boolean wasDefault = a.isDefaultAddress();
        addressRepository.delete(a);
        addressRepository.flush();
        if (wasDefault) {
            List<Address> rest = addressRepository.findByUserOrderByDefaultAddressDescIdDesc(user);
            if (!rest.isEmpty()) {
                rest.get(0).setDefaultAddress(true);
            }
        }
    }
}
