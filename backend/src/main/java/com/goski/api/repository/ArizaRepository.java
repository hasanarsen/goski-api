package com.goski.api.repository;

import com.goski.api.entity.Ariza;
import com.goski.api.entity.enums.ArizaDurum;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArizaRepository extends JpaRepository<Ariza, Long> {

    List<Ariza> findAllByOrderByOlusturmaZamaniDesc();

    List<Ariza> findByAboneKullaniciIdOrderByOlusturmaZamaniDesc(Long kullaniciId);

    long countByDurum(ArizaDurum durum);
}
