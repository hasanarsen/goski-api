package com.goski.api.repository;

import com.goski.api.entity.FcmToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public interface FcmTokenRepository extends JpaRepository<FcmToken, Long> {

    @Query("select token from FcmToken token where token.kullanici.id = :kullaniciId")
    List<FcmToken> findByKullaniciId(@Param("kullaniciId") Long kullaniciId);

    @Query("select token from FcmToken token where token.kullanici.id in :kullaniciIds")
    List<FcmToken> findByKullaniciIdIn(@Param("kullaniciIds") List<Long> kullaniciIds);

    Optional<FcmToken> findByToken(String token);

    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void deleteByToken(String token);
}
