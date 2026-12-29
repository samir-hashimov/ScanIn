package com.scanin.dao.repository;

import com.scanin.dao.entity.OfficeConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OfficeConfigRepository extends JpaRepository<OfficeConfig, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from OfficeConfig c where c.id = :id")
    java.util.Optional<OfficeConfig> findByIdForUpdate(@Param("id") Long id);

}
