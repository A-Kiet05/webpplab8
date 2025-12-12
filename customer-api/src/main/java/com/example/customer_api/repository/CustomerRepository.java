package com.example.customer_api.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.customer_api.entity.Customer;
import com.example.customer_api.entity.enums.CustomerStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    
    Optional<Customer> findByCustomerCode(String customerCode);
    
    Optional<Customer> findByEmail(String email);
    
    boolean existsByCustomerCode(String customerCode);
    
    boolean existsByEmail(String email);
    
    List<Customer> findByStatus(CustomerStatus status);
    
    @Query("SELECT c FROM Customer c WHERE " +
           "LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(c.customerCode) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Customer> searchCustomers(@Param("keyword") String keyword);

    @Query("SELECT c FROM Customer c WHERE " +
           // Điều kiện Tên: Tìm kiếm LIKE, HOẶC nếu 'name' là NULL/trống thì bỏ qua điều kiện này (1=1)
           "( (:name IS NULL OR :name = '') OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :name, '%')) ) AND " +
           
           // Điều kiện Email: Tìm kiếm LIKE, HOẶC nếu 'email' là NULL/trống thì bỏ qua điều kiện này (1=1)
           "( (:email IS NULL OR :email = '') OR LOWER(c.email) LIKE LOWER(CONCAT('%', :email, '%')) ) AND " +
           
           // Điều kiện Status: So sánh chính xác, HOẶC nếu 'status' là NULL/trống thì bỏ qua điều kiện này (1=1)
           "( (:status IS NULL OR :status = '') OR LOWER(c.status) = LOWER(:status) )")
    List<Customer> advancedSearch(
        @Param("name") String name,
        @Param("email") String email,
        @Param("status") String status);
}