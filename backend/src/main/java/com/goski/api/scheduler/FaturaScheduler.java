package com.goski.api.scheduler;

import com.goski.api.service.FaturaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FaturaScheduler {

    private final FaturaService faturaService;

    @Scheduled(cron = "0 0 0 1 * ?")
    public void aylikOtomatikFaturaKesimi() {
        int uretilen = faturaService.tumAktifSayaclarIcinFaturaUret();
        log.info("Aylık otomatik fatura kesimi tamamlandı. üretilenFaturaSayısı={}", uretilen);
    }

    @Scheduled(cron = "0 5 0 * * ?")
    public void gunlukGecikmisFaturaKontrolu() {
        int geciken = faturaService.gecikmisFaturalariGuncelle();
        if (geciken > 0) {
            log.info("Gecikmiş faturalar güncellendi. güncellenenFaturaSayısı={}", geciken);
        }
    }
}
