# GoSKİ Proje Kuralları (Copilot Instructions)

## Proje Özeti
GoSKİ, bir su idaresi için geliştirilen Akıllı Su Sayacı ve Abone Hizmetleri Portalıdır. Abone; tüketimini, faturalarını ve arıza durumlarını görür. İdare personeli; sayaç okumalarını, arızaları ve kaçak uyarılarını yönetir.

- **Backend:** Java 21, Spring Boot 3, Spring Data JPA, Spring Security (JWT), Flyway, PostgreSQL 16, Redis 7, Maven (`com.goski.api`)
- **Frontend:** React (Vite), React Router, Axios, Recharts
- **Altyapı:** Docker & Docker Compose

## İletişim ve Dil
- Tüm açıklamaları ve yanıtları **Türkçe** ver.
- Domain terimleri proje yönergesine uygun Türkçe adlarla kullanılır (`Kullanici`, `Abone`, `Sayac`, `Okuma`, `Tarife`, `TarifeKademe`, `Fatura`, `Odeme`, `Ariza`, `Duyuru`).

## Backend Mimari Kuralları
- Katmanlı mimariye sadık kal: `config`, `controller`, `service`, `repository`, `entity`, `dto`, `exception`, `scheduler`, `security`.
- **DTO Zorunluluğu:** JPA Entity sınıflarını asla doğrudan Controller'dan döndürme veya Request body olarak alma. Her zaman Request/Response DTO (tercihen Java `record`) kullan.
- **Dependency Injection:** Field injection (`@Autowired`) kullanma; her zaman Lombok `@RequiredArgsConstructor` ve `private final` ile constructor injection kullan.
- **Para ve Ölçüm Tipleri:** Tutar (`tutar`, `birimFiyat`, `sabitBedel`) ve tüketim (`degerM3`, `tuketimM3`) alanlarında asla `double`/`float` kullanma; her zaman `BigDecimal` kullan.
- **Validasyon ve Hata Yönetimi:** Tüm istek DTO'larında Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Positive` vb.) kullan. Hataları merkezi `@RestControllerAdvice` (`GlobalExceptionHandler`) üzerinden standart JSON formatında dön.
- **Veritabanı ve Flyway:** `spring.jpa.hibernate.ddl-auto=validate` kullan. Şema değişikliklerini yalnızca `backend/src/main/resources/db/migration/V{n}__aciklama.sql` dosyalarıyla yap.

## Güvenlik ve İş Kuralları
- Stateless JWT kimlik doğrulama ve 3 rol: `ABONE`, `PERSONEL`, `ADMIN`.
- `ABONE` rolü yalnızca kendi sayaç, fatura ve arıza kayıtlarına erişebilir; `PERSONEL` ve `ADMIN` tüm kayıtlara erişebilir.
- Şifreleri `BCryptPasswordEncoder` ile hash'le. Gizli anahtarları (JWT secret, DB şifresi) koda gömme; ortam değişkeni kullan.
- Kritik iş kuralları (kademeli tarife hesabı, son 3 ay ortalamasının 3 katı kaçak tespiti, okuma doğrulaması) mutlaka Service katmanında olmalı ve JUnit 5 + Mockito birim testleriyle doğrulanmalıdır.

## Çalışma Disiplini
- Yalnızca mevcut görevde/branch'te istenen dosyalara dokun; ilgisiz modülleri yeniden yazma.
- Backend değişikliği sonrası derleme veya testleri `backend` dizininde `.\mvnw.cmd test` (veya `.\mvnw.cmd test-compile`) ile doğrula.