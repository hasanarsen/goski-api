package com.goski.api.service;

import com.goski.api.dto.request.OkumaCreateRequest;
import com.goski.api.dto.response.OkumaResponse;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.OkumaKaynak;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OkumaService {

    private final OkumaRepository okumaRepository;
    private final SayacRepository sayacRepository;
    private final KullaniciRepository kullaniciRepository;
    private final RedisMetrikService redisMetrikService;
    private final BildirimService bildirimService;

    public List<OkumaResponse> getAll() {
        return okumaRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<OkumaResponse> getBySayacId(Long sayacId, String requesterEmail, boolean isStaff) {
        Sayac sayac = findSayac(sayacId);
        if (!isStaff && !sayac.getAbone().getKullanici().getEmail().equals(requesterEmail)) {
            throw new AccessDeniedException("Bu sayacın okumalarını görüntüleme yetkiniz yok.");
        }
        return okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(sayacId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OkumaResponse yeniOkumaEkle(OkumaCreateRequest request, String okuyanPersonelEmail) {
        Sayac sayac = findSayac(request.sayacId());
        if (sayac.getDurum() != SayacDurum.AKTIF) {
            throw new BusinessException("Sadece aktif sayaçlara okuma girilebilir.");
        }
        var okuyanPersonel = kullaniciRepository.findByEmail(okuyanPersonelEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Okumayı giren kullanıcı bulunamadı."));
        OffsetDateTime okumaZamani = request.okumaZamani() == null
                ? OffsetDateTime.now()
                : request.okumaZamani();

        if (okumaZamani.isAfter(OffsetDateTime.now())) {
            throw new BusinessException("Okuma zamanı gelecekte olamaz.");
        }
        if (okumaRepository.existsBySayacIdAndOkumaZamani(request.sayacId(), okumaZamani)) {
            throw new BusinessException("Bu sayaç için aynı zamanda kayıtlı bir okuma zaten var.");
        }

        var oncekiOkuma = okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(request.sayacId());
        if (oncekiOkuma.isPresent()
                && okumaZamani.isBefore(oncekiOkuma.get().getOkumaZamani())) {
            throw new BusinessException("Yeni okuma zamanı önceki okuma zamanından önce olamaz.");
        }
        if (oncekiOkuma.isPresent()
                && request.degerM3().compareTo(oncekiOkuma.get().getDegerM3()) <= 0) {
            throw new BusinessException("Yeni okuma değeri önceki okumadan büyük olmalıdır.");
        }

        if (oncekiOkuma.isPresent()) {
            BigDecimal guncelTuketim = request.degerM3().subtract(oncekiOkuma.get().getDegerM3());
            OffsetDateTime ucAyOnceGunBaslangici = okumaZamani
                    .atZoneSameInstant(ZoneId.of("Europe/Istanbul"))
                    .toLocalDate()
                    .minusMonths(3)
                    .atStartOfDay(ZoneId.of("Europe/Istanbul"))
                    .toOffsetDateTime();
            List<Okuma> sonUcAyOkumalari = okumaRepository
                    .findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                            request.sayacId(),
                            ucAyOnceGunBaslangici
                    );
            if (sonUcAyOkumalari.size() >= 2) {
                BigDecimal ucAylikTuketim = sonUcAyOkumalari.get(0).getDegerM3()
                        .subtract(sonUcAyOkumalari.get(sonUcAyOkumalari.size() - 1).getDegerM3());
                int donemSayisi = sonUcAyOkumalari.size() - 1;
                BigDecimal donemOrtalamasi = ucAylikTuketim.divide(
                        BigDecimal.valueOf(donemSayisi),
                        2,
                        RoundingMode.HALF_UP
                );
                if (guncelTuketim.compareTo(donemOrtalamasi.multiply(BigDecimal.valueOf(3))) > 0) {
                    sayac.setKacakSuphesi(true);
                    sayacRepository.save(sayac);
                    String konumBilgisi = sayac.getKonum() == null || sayac.getKonum().isBlank()
                            ? ""
                            : " · Konum: " + sayac.getKonum();
                    bildirimService.kullaniciyaBildirimOlustur(
                            sayac.getAbone().getKullanici(),
                            "Acil: Sayaçta kaçak şüphesi",
                            sayac.getSeriNo() + " seri numaralı sayacınızda (Abone: "
                                    + sayac.getAbone().getAboneNo() + konumBilgisi
                                    + ") olağan dışı su tüketimi nedeniyle kaçak şüphesi tespit edildi. "
                                    + "Lütfen tesisatınızı kontrol ediniz.",
                            BildirimTuru.GENEL
                    );
                    log.warn(
                            "Sayaçta kaçak şüphesi tespit edildi. sayaçId={}, güncelTüketim={}, üçAylıkOrtalama={}",
                            sayac.getId(),
                            guncelTuketim,
                            donemOrtalamasi
                    );
                }
            }
        }

        Okuma okuma = Okuma.builder()
                .sayac(sayac)
                .degerM3(request.degerM3())
                .okumaZamani(okumaZamani)
                .kaynak(request.kaynak())
                .okuyanPersonel(okuyanPersonel)
                .build();
        Okuma kaydedilenOkuma = okumaRepository.save(okuma);
        redisMetrikService.yeniOkumaKaydedildi(
                sayac.getId(),
                kaydedilenOkuma.getDegerM3(),
                kaydedilenOkuma.getOkumaZamani(),
                oncekiOkuma.map(Okuma::getDegerM3).orElse(null)
        );
        return toResponse(kaydedilenOkuma);
    }

    @Transactional
    public List<OkumaResponse> topluOkumaYukle(MultipartFile file, String okuyanPersonelEmail) {
        List<OkumaResponse> responses = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
                    continue;
                }

                String delimiter = trimmedLine.contains(";") ? ";" : ",";
                String[] columns = trimmedLine.split(java.util.regex.Pattern.quote(delimiter), -1);
                String firstColumn = columns[0].trim().toLowerCase(Locale.ROOT);
                if (firstColumn.startsWith("sayacid")
                        || firstColumn.startsWith("serino")
                        || firstColumn.startsWith("sayacserino")) {
                    continue;
                }

                boolean templateFormat = columns.length == 5;
                if (templateFormat && columns[3].isBlank()) {
                    continue;
                }
                if (!templateFormat && (columns.length < 2 || columns.length > 3)) {
                    throw csvBusinessException(lineNumber, "İki veya üç sütun ya da beş sütunlu şablon bekleniyor.");
                }

                try {
                    Long sayacId = resolveSayacId(columns[0].trim());
                    BigDecimal degerM3 = parseReadingValue(
                            columns[templateFormat ? 3 : 1],
                            delimiter
                    );
                    if (degerM3.signum() < 0) {
                        throw new NumberFormatException("Okuma değeri negatif olamaz.");
                    }
                    String timestamp = templateFormat ? columns[4] : columns.length == 3 ? columns[2] : "";
                    OffsetDateTime okumaZamani = !timestamp.isBlank()
                            ? OffsetDateTime.parse(timestamp.trim())
                            : null;
                    responses.add(yeniOkumaEkle(new OkumaCreateRequest(
                            sayacId,
                            degerM3,
                            okumaZamani,
                            OkumaKaynak.TOPLU
                    ), okuyanPersonelEmail));
                } catch (NumberFormatException | DateTimeParseException exception) {
                    throw csvBusinessException(lineNumber, "Sütun biçimi geçersiz.", exception);
                } catch (BusinessException exception) {
                    throw csvBusinessException(lineNumber, exception.getMessage(), exception);
                }
            }
        } catch (IOException exception) {
            throw new BusinessException("CSV dosyası okunamadı.", exception);
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public byte[] topluOkumaSablonuOlustur() {
        StringBuilder csv = new StringBuilder("\uFEFFseriNo,aboneNo,sonOkumaM3,yeniDegerM3,okumaZamani\r\n");
        for (Sayac sayac : sayacRepository.findByDurum(SayacDurum.AKTIF)) {
            BigDecimal sonOkumaDegeri = okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(sayac.getId())
                    .map(Okuma::getDegerM3)
                    .orElse(BigDecimal.ZERO);
            csv.append(csvColumn(sayac.getSeriNo())).append(',')
                    .append(csvColumn(sayac.getAbone().getAboneNo())).append(',')
                    .append(sonOkumaDegeri.toPlainString()).append(",,\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private Long resolveSayacId(String identifier) {
        if (identifier.matches("\\d+")) {
            Long sayacId = Long.valueOf(identifier);
            if (sayacId <= 0) {
                throw new NumberFormatException("Sayaç kimliği pozitif olmalıdır.");
            }
            return sayacId;
        }
        return sayacRepository.findBySeriNoIgnoreCase(identifier)
                .map(Sayac::getId)
                .orElseThrow(() -> new BusinessException(
                        "Seri numarası ile eşleşen sayaç bulunamadı: " + identifier
                ));
    }

    private BigDecimal parseReadingValue(String value, String delimiter) {
        String normalizedValue = value.trim();
        if (";".equals(delimiter) && normalizedValue.contains(",")) {
            if (normalizedValue.contains(".")) {
                normalizedValue = normalizedValue.replace(".", "");
            }
            normalizedValue = normalizedValue.replace(',', '.');
        }
        return new BigDecimal(normalizedValue);
    }

    private String csvColumn(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\r") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private BusinessException csvBusinessException(int lineNumber, String message) {
        return new BusinessException("CSV " + lineNumber + ". satır: " + message);
    }

    private BusinessException csvBusinessException(
            int lineNumber,
            String message,
            RuntimeException cause
    ) {
        return new BusinessException("CSV " + lineNumber + ". satır: " + message, cause);
    }

    private Sayac findSayac(Long sayacId) {
        return sayacRepository.findById(sayacId)
                .orElseThrow(() -> new ResourceNotFoundException("Sayaç bulunamadı."));
    }

    private OkumaResponse toResponse(Okuma okuma) {
        Sayac sayac = okuma.getSayac();
        return new OkumaResponse(
                okuma.getId(),
                sayac.getId(),
                sayac.getSeriNo(),
                okuma.getDegerM3(),
                okuma.getOkumaZamani(),
                okuma.getKaynak(),
                okuma.getOkuyanPersonel() == null ? null : okuma.getOkuyanPersonel().getEmail(),
                sayac.getKacakSuphesi()
        );
    }
}
