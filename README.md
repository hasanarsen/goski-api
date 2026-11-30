# GoSKİ Akıllı Su Sayacı ve Abone Hizmetleri Portalı

GoSKİ, abonelerin su tüketimi, faturaları, sayaçları ve arıza başvurularını takip edebildiği; idare personeli ile yöneticilerin sayaç okuma, tarife, fatura ve operasyon süreçlerini yönettiği bir web uygulamasıdır.

## Mimari

```text
Tarayıcı
   │
   ▼
React + Nginx (localhost:3000)
   │ /api/ istekleri
   ▼
Spring Boot REST API (localhost:8080)
   ├── PostgreSQL 16 (veri ve Flyway şeması)
   └── Redis 7 (önbellek, hız sınırı ve metrikler)
```

Docker Compose dört servisi tek ağda başlatır. Nginx, uygulamanın statik dosyalarını sunar, React Router yollarını `index.html`'e yönlendirir ve API çağrılarını backend'e proxy eder.

## Teknoloji yığını

| Teknoloji | Projedeki rolü |
|---|---|
| Java 21, Spring Boot, Spring Data JPA | Katmanlı REST backend'i, güvenlik ve veritabanı erişimi |
| Spring Security, JWT, BCrypt | Stateless kimlik doğrulama ve rol tabanlı erişim |
| PostgreSQL 16 | Abone, sayaç, okuma, tarife, fatura, ödeme ve diğer kalıcı kayıtlar |
| Flyway | Veritabanı şema sürümleri ve migration'lar |
| Redis 7 | Duyuru/tarife önbelleği, giriş rate limiting'i ve günlük operasyon metrikleri |
| React, Vite, React Router, Axios, Recharts | Abone ve idare web arayüzleri, yönlendirme, API istemcisi ve grafikler |
| Nginx | Frontend statik sunumu, SPA fallback ve `/api/` reverse proxy |
| OpenPDF | Fatura PDF çıktısı |
| Apache POI | Fatura Excel çıktısı ve toplu okuma dosyaları |
| SMTP | İsteğe bağlı e-posta bildirimleri |
| Firebase Admin SDK ve Firebase Cloud Messaging | İsteğe bağlı push bildirimleri |
| Docker Compose | PostgreSQL, Redis, backend ve frontend'i birlikte çalıştırma |

## Temel özellikler

**Abone portalı**
- Tüketim ve sayaç bilgilerini görüntüleme.
- Fatura ve ödeme durumlarını takip etme, fatura PDF'ini indirme ve ödeme işlemi başlatma.
- Arıza kaydı oluşturma ve durumunu takip etme.
- Duyuru ve bildirimleri görüntüleme; Firebase yapılandırıldığında push bildirimi alma.
- Yeni hesap oluşturup abone hizmet başvurusu yapma.

**Personel ve yönetici paneli**
- Abone başvurularını onaylama/reddetme; kullanıcı, sayaç ve okuma kayıtlarını yönetme.
- Tekil veya toplu fatura üretme, gecikmiş faturaları ve ödemeleri takip etme; Excel çıktısı alma.
- Tarife ve tarife kademelerini yönetme, kaçak uyarılarını inceleme, arıza kayıtlarını atama/çözme.
- Duyuru ve bildirim yayımlama, operasyon dashboard'unu inceleme.

## Hızlı başlangıç

Gereksinimler: Docker Desktop (Docker Compose v2 eklentisi dahil) ve internet bağlantısı. Proje kök dizininde:

```powershell
docker compose up --build
```

İlk derlemede Maven ve npm bağımlılıkları indirilir; servisler hazır olduğunda:

| Servis | Adres |
|---|---|
| Web portalı | http://localhost:3000 |
| Backend API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |

Konteynerleri durdurmak için `Ctrl+C`; arka planda başlatmak için `docker compose up --build -d` kullanın. `docker compose down` konteynerleri durdurur, fakat `pgdata` verisini korur. Veritabanını da tamamen sıfırlamak için `docker compose down -v` kullanılır; bu işlem PostgreSQL verisini siler.

Yerel kullanımda kolaylık için Compose, veritabanı kullanıcısı/parolası ve yalnızca geliştirme amaçlı bir JWT anahtarı tanımlar. Üretim ortamında veritabanı parolalarını ve `JWT_SECRET` değerini mutlaka değiştirin; örnek değerleri gerçek ortamda kullanmayın.

## Yerel geliştirme

Java 21, Node.js 22 ve npm gerekir. Önce PostgreSQL ile Redis'i konteynerlerde başlatabilirsiniz:

```powershell
docker compose up -d postgres redis
```

Backend'i `backend` dizininden çalıştırın:

```powershell
.\mvnw.cmd spring-boot:run
```

Frontend'i ayrı bir terminalde `frontend` dizininden çalıştırın:

```powershell
npm ci
npm run dev
```

Vite geliştirme sunucusu varsayılan olarak http://localhost:5173 adresindedir; Axios'un geliştirme varsayılanı API için `http://localhost:8080/api` adresini kullanır. `backend/src/main/resources/application.yml` veritabanı ve Redis için yerel varsayılanları içerir. Ortam ayarlarını özelleştirmek için proje kökünde `.env.example` dosyasını `.env` olarak kopyalayın. Compose, `.env` değerlerini SMTP, JWT ve Firebase yapılandırması için kullanır; gizli değerleri Git'e eklemeyin.

SMTP ve Firebase isteğe bağlıdır. E-posta için `.env` içinde `MAIL_ENABLED=true` ve SMTP hesap değişkenlerini tanımlayın. Backend Firebase Admin SDK, `FIREBASE_CREDENTIALS_PATH` ile gösterilen servis hesabı dosyasını kullanır; bu gizli dosya imaja dahil edilmez, Compose servisine salt okunur bir secret/volume olarak bağlanmalıdır. Web push için `VITE_FIREBASE_*` istemci ayarları frontend imajı derlenirken build argümanlarına aktarılır. Firebase ayarları boşken push bildirimi kullanılmaz.

## Hazır Test Hesapları

İlk açılışta backend aşağıdaki kullanıcıları, üç demo abonesini ve başlangıç tarifelerini oluşturur. Demo aboneleri için son 90, 60, 30 ve 2 güne ait örnek sayaç okumaları eklenir.

| E-posta | Abone No | Şifre | Rol | Abone Tipi |
|---|---|---|---|---|
| `admin@goski.com` | — | `Admin123!` | `ADMIN` | — |
| `personel@goski.com` | — | `Personel123!` | `PERSONEL` | — |
| `ahmet@goski.com` | `ABN-1001` | `Abone123!` | `ABONE` | `KONUT` |
| `zeynep@goski.com` | `ABN-1002` | `Abone123!` | `ABONE` | `TICARI` |
| `sanayi@goski.com` | `ABN-1003` | `Abone123!` | `ABONE` | `SANAYI` |

Bu hesaplar yalnızca yerel geliştirme içindir; internete açık ortamlarda kullanmayın. Seed verileri yalnızca veritabanında hiç abone yoksa oluşturulur. Yeni abone, portaldaki **Kayıt Ol** ekranında e-posta ve en az 6 karakterli şifre ile hesap oluşturur. Ardından abone hizmet başvurusunu tamamlar; başvuru idare personeli/yöneticisi tarafından onaylandığında hizmet hesabı etkinleşir.

## API dokümantasyonu

Swagger UI: http://localhost:8080/swagger-ui.html

| Alan | Temel uç noktalar |
|---|---|
| Kimlik doğrulama | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me` |
| Abone | `GET /api/aboneler/me`, `GET /api/aboneler`, `POST /api/aboneler/basvuru`, `PATCH /api/aboneler/{id}/onayla`, `PATCH /api/aboneler/{id}/reddet` |
| Sayaç | `GET /api/sayaclar/me`, `GET /api/sayaclar`, `GET /api/sayaclar/{id}/tuketim`, oluşturma için `POST /api/sayaclar`, güncelleme/silme için `PUT`/`DELETE /api/sayaclar/{id}` |
| Okuma | `GET` ve `POST /api/okumalar`, `POST /api/okumalar/toplu` (dosya yükleme), `GET /api/okumalar/toplu/sablon` |
| Fatura, PDF ve Excel | `GET /api/faturalar`, `GET /api/faturalar/{id}/pdf`, `GET /api/faturalar/excel`, `POST /api/faturalar/olustur/{sayacId}`, `POST /api/faturalar/toplu-uret`, `POST /api/faturalar/{id}/ode` |
| Tarife | `GET` ve `POST /api/tarifeler`, `PUT /api/tarifeler/{id}`, `PUT /api/tarifeler/{id}/kademeler` |
| Arıza | `GET` ve `POST /api/arizalar`, `PATCH /api/arizalar/{id}/ata`, `PATCH /api/arizalar/{id}/coz` |
| Duyuru | `GET /api/duyurular`, `GET /api/duyurular/tumu`, oluşturma için `POST /api/duyurular`, güncelleme/silme için `PUT`/`DELETE /api/duyurular/{id}` |
| Bildirim | `GET /api/bildirimler/benimkiler`, `GET /api/bildirimler/okunmamis-sayisi`, `PATCH /api/bildirimler/{id}/okundu`, `POST /api/bildirimler/fcm-token` |
| Dashboard | `GET /api/dashboard` |

Erişim, kullanıcı rolüne göre sınırlandırılır. Abone kendi kayıtlarını görür; personel ve yöneticiler yetkili yönetim işlemlerini yapar.

## Test ve derleme

Backend testleri (`backend` dizininden):

```powershell
.\mvnw.cmd test
```

Fatura hesaplama ve kaçak tespiti için PostgreSQL/Flyway entegrasyon testleri Testcontainers ile çalışır; `.\mvnw.cmd test` komutuyla otomatik başlar ve Docker'ın açık olmasını gerektirir.

Frontend üretim derlemesi (`frontend` dizininden):

```powershell
npm ci
npm run build
```

## Önemli iş kuralları

- Tüketim bedeli, abonenin tarifesindeki ardışık kademelere göre hesaplanır; sabit bedel ayrıca uygulanır.
- Kaçak şüphesi, son üç aylık ortalama tüketimin üç katını aşan okumalarla değerlendirilir.
- Okuma kayıtlarında sayaç ve önceki okuma değerlerine göre doğrulama yapılır.
- Aylık otomatik fatura üretimi her ayın ilk günü; gecikmiş fatura kontrolü her gün zamanlanmış görevlerle çalışır.
- Giriş denemeleri Redis tabanlı rate limiting ile sınırlandırılır (varsayılan olarak kullanıcı başına 60 saniyede en fazla 5 deneme).
