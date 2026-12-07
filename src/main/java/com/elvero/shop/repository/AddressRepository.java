package com.elvero.shop.repository;

import com.elvero.shop.entity.Address;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {
    // Get all addresses belonging to a customer
    List<Address> findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(Long userId);

    // Count customer's addresses
    long countByUser_Id(Long userId);
    /** Default address first, then newest first (the ordering used throughout the Node API). */
    @Query("select a from Address a where a.user.id = :userId order by a.isDefault desc, a.createdAt desc")
    List<Address> findByUserIdOrdered(@Param("userId") Long userId);
    Optional<Address> findByIdAndUser_Id(Long id, Long userId);

    // Find an address belonging to a particular customer

    // Lock an address while updating it
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a FROM Address a
        WHERE a.id = :addressId
        AND a.user.id = :userId
    """)
    Optional<Address> findByIdAndUserIdForUpdate(
            @Param("addressId") Long addressId,
            @Param("userId") Long userId
    );

    // Find the oldest remaining address
    Optional<Address> findFirstByUser_IdOrderByCreatedAtAsc(Long userId);
    Optional<Address> findFirstByUser_IdAndIsDefaultTrue(Long userId);

    // Reset all default addresses for a customer
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("""
        UPDATE Address a
        SET a.isDefault = false
        WHERE a.user.id = :userId
    """)
    void clearDefaultAddresses(@Param("userId") Long userId);
}
