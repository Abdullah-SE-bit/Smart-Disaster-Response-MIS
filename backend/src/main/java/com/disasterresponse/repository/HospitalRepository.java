package com.disasterresponse.repository;

import com.disasterresponse.model.Hospital;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** UC-15 to UC-17 */
@Repository
public interface HospitalRepository extends JpaRepository<Hospital, Long> {
    List<Hospital> findByLocationContainingIgnoreCase(String location);
    List<Hospital> findByAvailableBedsGreaterThan(int minBeds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM Hospital h WHERE h.hospitalId = :id")
    Optional<Hospital> findByIdForUpdate(@Param("id") Long hospitalId);

    @Modifying
    @Transactional
    @Query("UPDATE Hospital h SET h.availableBeds = h.availableBeds - 1 WHERE h.hospitalId = :id AND h.availableBeds > 0")
    int decrementBed(@Param("id") Long hospitalId);

    @Modifying
    @Transactional
    @Query("UPDATE Hospital h SET h.availableBeds = h.availableBeds + 1 WHERE h.hospitalId = :id")
    int incrementBed(@Param("id") Long hospitalId);
}
