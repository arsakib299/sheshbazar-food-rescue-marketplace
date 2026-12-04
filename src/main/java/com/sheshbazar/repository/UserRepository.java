package com.sheshbazar.repository;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends Repository<User> {

    Optional<User> findByLogin(String emailOrMobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    /** Inserts the user row plus its role row (customers / sellers) and returns the new id. */
    long insert(User user);

    void updateLoginState(User user);

    void markMobileVerified(long userId);

    void markEmailVerified(long userId);

    /** Changes name and mobile; {@code mobileVerified} is reset when the number changes. */
    void updateProfile(long userId, String fullName, String mobile, boolean mobileVerified);

    void updatePassword(long userId, String passwordHash);

    void updateSellerStatus(Seller seller);

    void updateSellerThresholds(long sellerId, String csv);

    void updateCustomerNoShow(Customer customer);

    void setActive(long userId, boolean active);

    List<Seller> findSellers(SellerStatus statusOrNull);

    List<Customer> findCustomers();

    List<Long> findAdminIds();

    long countByRole(Role role);

    long countSellersByStatus(SellerStatus status);
}
