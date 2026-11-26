package com.goski.api.repository;

import com.goski.api.entity.Bildirim;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BildirimRepository extends JpaRepository<Bildirim, Long> {

    List<Bildirim> findByKullaniciIdOrderByOlusturmaZamaniDesc(Long kullaniciId);

    List<Bildirim> findByKullaniciIdAndOkunduFalse(Long kullaniciId);

    long countByKullaniciIdAndOkunduFalse(Long kullaniciId);
}
