package com.scanin.dao.repository;

import com.scanin.dao.entity.User;
import com.scanin.util.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<User> findByEmployeeCode(String employeeCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.employeeCode = :employeeCode")
    Optional<User> findByEmployeeCodeForUpdate(@Param("employeeCode") String employeeCode);

    java.util.List<User> findAllByRoleAndActiveTrue(Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    Optional<User> findTopByOrderByIdDesc();
}
