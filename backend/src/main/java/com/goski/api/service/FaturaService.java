package com.goski.api.service;

import com.goski.api.dto.response.FaturaResponse;
import com.goski.api.dto.response.OdemeResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Fatura;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Odeme;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.entity.enums.OdemeYontem;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.FaturaRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OdemeRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class FaturaService {

    private final FaturaRepository faturaRepository;
    private final OdemeRepository odemeRepository;
    private final SayacRepository sayacRepository;
    private final OkumaRepository okumaRepository;
    private final TarifeRepository tarifeRepository;
    private final TarifeKademeRepository tarifeKademeRepository;
    private final KullaniciRepository kullaniciRepository;
    private final TransactionTemplate transactionTemplate;
    private final BildirimService bildirimService;

    public BigDecimal kademeliTutarHesapla(
            BigDecimal tuketimM3,
            Tarife tarife,
            List<TarifeKademe> kademeler
    ) {
        BigDecimal tutar = tarife.getSabitBedel();
        for (TarifeKademe kademe : kademeler.stream()
                .sorted(Comparator.comparing(TarifeKademe::getAltLimitM3))
                .toList()) {
            BigDecimal altLimit = kademe.getAltLimitM3();
            if (tuketimM3.compareTo(altLimit) <= 0) {
                continue;
            }

            BigDecimal kademeTuketimi = kademe.getUstLimitM3() == null
                    ? tuketimM3.subtract(altLimit)
                    : tuketimM3.min(kademe.getUstLimitM3()).subtract(altLimit);
            tutar = tutar.add(kademeTuketimi.multiply(kademe.getBirimFiyat()));
        }
        return tutar.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public FaturaResponse sayacIcinFaturaOlustur(Long sayacId) {
        Sayac sayac = findSayac(sayacId);
        if (sayac.getDurum() != SayacDurum.AKTIF) {
            throw new BusinessException("Sadece aktif sayaçlar için fatura oluşturulabilir.");
        }
        Abone abone = sayac.getAbone();
        if (abone.getDurum() != AboneDurum.AKTIF) {
            throw new BusinessException("Sadece aktif abonelikler için fatura oluşturulabilir.");
        }
        List<Okuma> okumalar = okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(sayacId);
        if (okumalar.size() < 2) {
            throw new BusinessException("Fatura oluşturmak için en az iki sayaç okuması gereklidir.");
        }

        Okuma sonOkuma = okumalar.get(0);
        LocalDate donemBitis = sonOkuma.getOkumaZamani().toLocalDate();
        Fatura sonFatura = faturaRepository.findFirstBySayacIdOrderByDonemBitisDesc(sayacId)
                .orElse(null);

        Okuma baslangicOkumasi;
        if (sonFatura == null) {
            baslangicOkumasi = okumalar.get(okumalar.size() - 1);
        } else {
            if (!donemBitis.isAfter(sonFatura.getDonemBitis())) {
                throw new BusinessException("Son fatura döneminden sonra yeni sayaç okuması bulunamadı.");
            }
            baslangicOkumasi = okumalar.stream()
                    .filter(okuma -> !okuma.getOkumaZamani().toLocalDate()
                            .isAfter(sonFatura.getDonemBitis()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            "Son fatura dönemine ait sayaç okuması bulunamadı."
                    ));
        }

        LocalDate donemBaslangic = baslangicOkumasi.getOkumaZamani().toLocalDate();
        BigDecimal tuketimM3 = sonOkuma.getDegerM3().subtract(baslangicOkumasi.getDegerM3());
        if (tuketimM3.signum() < 0) {
            throw new BusinessException("Sayaç tüketimi negatif olamaz.");
        }

        Tarife tarife = tarifeRepository
                .findGecerliTarifeler(abone.getAboneTipi(), donemBitis).stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException("Abone tipi için tanımlı tarife bulunamadı."));
        List<TarifeKademe> kademeler = tarifeKademeRepository
                .findByTarifeIdOrderByAltLimitM3Asc(tarife.getId());

        Fatura fatura = Fatura.builder()
                .abone(abone)
                .sayac(sayac)
                .tarife(tarife)
                .donemBaslangic(donemBaslangic)
                .donemBitis(donemBitis)
                .tuketimM3(tuketimM3)
                .tutar(kademeliTutarHesapla(tuketimM3, tarife, kademeler))
                .sonOdemeTarihi(LocalDate.now().plusDays(15))
                .durum(FaturaDurum.BEKLIYOR)
                .build();
        Fatura kaydedilenFatura = faturaRepository.save(fatura);
        bildirimService.kullaniciyaBildirimOlustur(
                abone.getKullanici(),
                "Yeni faturanız oluşturuldu",
                donemBaslangic + " - " + donemBitis + " dönemi için "
                        + fatura.getTutar() + " TL tutarında faturanız oluşturuldu.",
                BildirimTuru.FATURA
        );
        return toResponse(kaydedilenFatura);
    }

    public int tumAktifSayaclarIcinFaturaUret() {
        int uretilenFaturaSayisi = 0;
        for (Sayac sayac : sayacRepository.findByDurum(SayacDurum.AKTIF)) {
            try {
                transactionTemplate.execute(status -> sayacIcinFaturaOlustur(sayac.getId()));
                uretilenFaturaSayisi++;
            } catch (BusinessException exception) {
                log.warn(
                        "Sayaç için fatura üretimi atlandı. sayacId={}, neden={}",
                        sayac.getId(),
                        exception.getMessage()
                );
            }
        }
        return uretilenFaturaSayisi;
    }

    @Transactional
    public int gecikmisFaturalariGuncelle() {
        List<Fatura> gecikenFaturalar = faturaRepository.findByDurumAndSonOdemeTarihiBefore(
                FaturaDurum.BEKLIYOR,
                LocalDate.now()
        );
        gecikenFaturalar.forEach(fatura -> {
            fatura.setDurum(FaturaDurum.GECIKMIS);
            bildirimService.kullaniciyaBildirimOlustur(
                    fatura.getAbone().getKullanici(),
                    "Faturanızın son ödeme tarihi geçti",
                    fatura.getDonemBaslangic() + " - " + fatura.getDonemBitis()
                            + " dönemi için " + fatura.getTutar()
                            + " TL tutarındaki faturanız gecikmeye düşmüştür.",
                    BildirimTuru.FATURA
            );
        });
        faturaRepository.saveAll(gecikenFaturalar);
        return gecikenFaturalar.size();
    }

    @Transactional
    public OdemeResponse faturaOde(Long faturaId, String email) {
        Fatura fatura = findFaturaYetkili(faturaId, email);
        if (fatura.getDurum() == FaturaDurum.ODENDI) {
            throw new BusinessException("Bu fatura daha önce ödenmiş.");
        }

        fatura.setDurum(FaturaDurum.ODENDI);
        faturaRepository.save(fatura);

        String referansNo = "SIM-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase(java.util.Locale.ROOT);
        Odeme odeme = Odeme.builder()
                .fatura(fatura)
                .tutar(fatura.getTutar())
                .odemeZamani(OffsetDateTime.now())
                .yontem(OdemeYontem.SIMULASYON)
                .referansNo(referansNo)
                .build();
        Odeme kaydedilenOdeme = odemeRepository.save(odeme);
        bildirimService.kullaniciyaBildirimOlustur(
                fatura.getAbone().getKullanici(),
                "Fatura ödemeniz onaylandı",
                fatura.getDonemBaslangic() + " - " + fatura.getDonemBitis()
                        + " dönemi için " + fatura.getTutar()
                        + " TL tutarındaki ödemeniz alındı. Referans numarası: "
                        + kaydedilenOdeme.getReferansNo() + ".",
                BildirimTuru.FATURA
        );
        return toOdemeResponse(kaydedilenOdeme);
    }

    @Transactional(readOnly = true)
    public List<FaturaResponse> kullaniciFaturalariniGetir(String email) {
        Kullanici kullanici = findKullanici(email);
        List<Fatura> faturalar = isPersonel(kullanici)
                ? faturaRepository.findAll()
                : faturaRepository.findByAboneKullaniciIdOrderByDonemBitisDesc(kullanici.getId());
        return faturalar.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FaturaResponse faturaGetirYetkili(Long faturaId, String email) {
        return toResponse(findFaturaYetkili(faturaId, email));
    }

    private Fatura findFaturaYetkili(Long faturaId, String email) {
        Kullanici kullanici = findKullanici(email);
        Fatura fatura = faturaRepository.findById(faturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura bulunamadı."));
        if (!isPersonel(kullanici)
                && !fatura.getAbone().getKullanici().getId().equals(kullanici.getId())) {
            throw new AccessDeniedException("Bu faturaya erişim yetkiniz yok.");
        }
        return fatura;
    }

    private boolean isPersonel(Kullanici kullanici) {
        return kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.PERSONEL;
    }

    private Sayac findSayac(Long sayacId) {
        return sayacRepository.findById(sayacId)
                .orElseThrow(() -> new ResourceNotFoundException("Sayaç bulunamadı."));
    }

    private Kullanici findKullanici(String email) {
        return kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private FaturaResponse toResponse(Fatura fatura) {
        Abone abone = fatura.getAbone();
        Sayac sayac = fatura.getSayac();
        Tarife tarife = fatura.getTarife();
        List<OdemeResponse> odemeler = odemeRepository
                .findByFaturaIdOrderByOdemeZamaniDesc(fatura.getId()).stream()
                .map(this::toOdemeResponse)
                .toList();
        return new FaturaResponse(
                fatura.getId(),
                abone.getId(),
                abone.getAboneNo(),
                sayac.getId(),
                sayac.getSeriNo(),
                tarife.getId(),
                tarife.getAd(),
                fatura.getDonemBaslangic(),
                fatura.getDonemBitis(),
                fatura.getTuketimM3(),
                fatura.getTutar(),
                fatura.getSonOdemeTarihi(),
                fatura.getDurum(),
                odemeler
        );
    }

    private OdemeResponse toOdemeResponse(Odeme odeme) {
        return new OdemeResponse(
                odeme.getId(),
                odeme.getFatura().getId(),
                odeme.getTutar(),
                odeme.getOdemeZamani(),
                odeme.getYontem(),
                odeme.getReferansNo()
        );
    }
}
