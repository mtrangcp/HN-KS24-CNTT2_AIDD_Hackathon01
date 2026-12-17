package com.pawcare.repository;

import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StayRepository extends JpaRepository<Stay, Long> {
  @Query("""
      select s from Stay s
      where (:status is null or s.status = :status)
        and locate(lower(:petName), lower(s.petName)) > 0
      order by s.id
      """)
  List<Stay> search(@Param("petName") String petName, @Param("status") StayStatus status);

  long countByCheckInDateAndKennelTypeAndStatus(
      LocalDate checkInDate, KennelType kennelType, StayStatus status);

  List<Stay> findByCheckInDate(LocalDate checkInDate);
}
