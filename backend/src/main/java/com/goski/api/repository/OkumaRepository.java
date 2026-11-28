package com.goski.api.repository;

import com.goski.api.entity.Okuma;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OkumaRepository extends JpaRepository<Okuma, Long> {

    Optional<Okuma> findFirstBySayacIdOrderByOkumaZamaniDesc(Long sayacId);

    Optional<Okuma> findFirstBySayacIdAndOkumaZamaniBeforeOrderByOkumaZamaniDesc(
            Long sayacId,
            OffsetDateTime okumaZamani
    );

    boolean existsBySayacIdAndOkumaZamani(Long sayacId, OffsetDateTime okumaZamani);

    List<Okuma> findByOkumaZamaniGreaterThanEqualAndOkumaZamaniLessThan(
            OffsetDateTime baslangicZamani,
            OffsetDateTime bitisZamani
    );

    List<Okuma> findBySayacIdAndOkumaZamaniAfterOrderByOkumaZamaniDesc(
            Long sayacId,
            OffsetDateTime baslangicZamani
    );

    List<Okuma> findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
            Long sayacId,
            OffsetDateTime baslangicZamani
    );

    List<Okuma> findBySayacIdOrderByOkumaZamaniAsc(Long sayacId);

    List<Okuma> findBySayacIdOrderByOkumaZamaniDesc(Long sayacId);
}
