package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.goski.api.entity.Abone;
import com.goski.api.entity.Fatura;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Odeme;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.entity.enums.Rol;
import com.goski.api.repository.FaturaRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OdemeRepository;
import com.goski.api.repository.TarifeKademeRepository;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class FaturaExportServiceTest {

    @Mock
    private FaturaRepository faturaRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private TarifeKademeRepository tarifeKademeRepository;

    @Mock
    private OdemeRepository odemeRepository;

    @InjectMocks
    private FaturaExportService faturaExportService;

    @Test
    void faturaPdfOlusturGecerliPdfOlusturur() {
        Kullanici kullanici = Kullanici.builder().id(1L).rol(Rol.ABONE).build();
        Fatura fatura = fatura(12L, kullanici);
        when(kullaniciRepository.findByEmail("abone@goski.test")).thenReturn(Optional.of(kullanici));
        when(faturaRepository.findById(12L)).thenReturn(Optional.of(fatura));
        when(tarifeKademeRepository.findByTarifeIdOrderByAltLimitM3Asc(3L)).thenReturn(List.of());
        when(odemeRepository.findByFaturaIdOrderByOdemeZamaniDesc(12L)).thenReturn(List.of());

        byte[] pdf = faturaExportService.faturaPdfOlustur(12L, "abone@goski.test");

        assertTrue(pdf.length > 0);
        assertArrayEquals("%PDF-".getBytes(), java.util.Arrays.copyOf(pdf, 5));
    }

    @Test
    void faturaPdfOlusturBaskaAboneninFaturasindaErisimiReddeder() {
        Kullanici currentUser = Kullanici.builder().id(1L).rol(Rol.ABONE).build();
        Kullanici invoiceOwner = Kullanici.builder().id(2L).rol(Rol.ABONE).build();
        Fatura fatura = fatura(12L, invoiceOwner);
        when(kullaniciRepository.findByEmail("abone@goski.test"))
                .thenReturn(Optional.of(currentUser));
        when(faturaRepository.findById(12L)).thenReturn(Optional.of(fatura));

        assertThrows(
                AccessDeniedException.class,
                () -> faturaExportService.faturaPdfOlustur(12L, "abone@goski.test")
        );
    }

    @Test
    void faturalarExcelOlusturGecerliFaturaSayfasiOlusturur() throws Exception {
        Kullanici kullanici = Kullanici.builder().id(1L).rol(Rol.ABONE).build();
        Fatura fatura = fatura(12L, kullanici);
        when(kullaniciRepository.findByEmail("abone@goski.test")).thenReturn(Optional.of(kullanici));
        when(faturaRepository.findByAboneKullaniciIdOrderByDonemBitisDesc(1L))
                .thenReturn(List.of(fatura));
        when(odemeRepository.findByFaturaIdOrderByOdemeZamaniDesc(12L)).thenReturn(List.of());

        byte[] excel = faturaExportService.faturalarExcelOlustur("abone@goski.test", null);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excel))) {
            var sheet = workbook.getSheet("Faturalar");
            assertNotNull(sheet);
            assertEquals("Fatura No", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Abone No", sheet.getRow(0).getCell(1).getStringCellValue());
            assertEquals("Sayaç Seri No", sheet.getRow(0).getCell(3).getStringCellValue());
            assertEquals(12, (int) sheet.getRow(1).getCell(0).getNumericCellValue());
            assertEquals("AB-100", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals("Örnek Abone", sheet.getRow(1).getCell(2).getStringCellValue());
        }
    }

    private Fatura fatura(Long id, Kullanici kullanici) {
        Abone abone = Abone.builder()
                .id(5L)
                .kullanici(kullanici)
                .aboneNo("AB-100")
                .adSoyad("Örnek Abone")
                .adres("Çankaya, Ankara")
                .aboneTipi(AboneTipi.KONUT)
                .build();
        Sayac sayac = Sayac.builder().id(7L).abone(abone).seriNo("SAY-007").build();
        Tarife tarife = Tarife.builder()
                .id(3L)
                .ad("Konut tarifesi")
                .aboneTipi(AboneTipi.KONUT)
                .sabitBedel(new BigDecimal("10.00"))
                .build();
        return Fatura.builder()
                .id(id)
                .abone(abone)
                .sayac(sayac)
                .tarife(tarife)
                .donemBaslangic(LocalDate.of(2026, 1, 1))
                .donemBitis(LocalDate.of(2026, 1, 31))
                .tuketimM3(new BigDecimal("12.500"))
                .tutar(new BigDecimal("42.50"))
                .sonOdemeTarihi(LocalDate.of(2026, 2, 15))
                .durum(FaturaDurum.BEKLIYOR)
                .build();
    }
}
