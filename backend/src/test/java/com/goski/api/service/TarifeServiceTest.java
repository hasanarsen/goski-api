package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.TarifeKademeRequest;
import com.goski.api.dto.request.TarifeKademeleriUpdateRequest;
import com.goski.api.dto.response.TarifeResponse;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.exception.BusinessException;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TarifeServiceTest {

    @Mock
    private TarifeRepository tarifeRepository;

    @Mock
    private TarifeKademeRepository tarifeKademeRepository;

    @InjectMocks
    private TarifeService tarifeService;

    @Test
    void replaceKademelerGecerliZinciriSilerBosaltirVeKaydeder() {
        Tarife tarife = tarife();
        List<TarifeKademeRequest> istekKademeleri = List.of(
                kademe("0", "10", "1.25"),
                kademe("10", "20", "2.50"),
                kademe("20", "35", "3.75"),
                kademe("35", null, "5.00")
        );
        when(tarifeRepository.findById(5L)).thenReturn(Optional.of(tarife));
        when(tarifeKademeRepository.findByTarifeIdOrderByAltLimitM3Asc(5L))
                .thenReturn(List.of());

        TarifeResponse response = tarifeService.replaceKademeler(
                5L, new TarifeKademeleriUpdateRequest(istekKademeleri)
        );

        assertEquals(5L, response.id());
        InOrder inOrder = inOrder(tarifeKademeRepository);
        inOrder.verify(tarifeKademeRepository).deleteByTarifeId(5L);
        inOrder.verify(tarifeKademeRepository).flush();
        inOrder.verify(tarifeKademeRepository).saveAll(anyList());
    }

    @Test
    void replaceKademelerIlkKademeSifirdanBaslamazsaReddeder() {
        assertInvalidChain(List.of(kademe("1", "10", "1"), kademe("10", null, "2")));
    }

    @Test
    void replaceKademelerBoslukVeyaCakismaVarsaReddeder() {
        assertInvalidChain(List.of(kademe("0", "10", "1"), kademe("15", null, "2")));
        assertInvalidChain(List.of(kademe("0", "15", "1"), kademe("10", null, "2")));
    }

    @Test
    void replaceKademelerAraKademeSinirsizVeyaSonKademeSinirliysaReddeder() {
        assertInvalidChain(List.of(kademe("0", null, "1"), kademe("10", null, "2")));
        assertInvalidChain(List.of(kademe("0", "10", "1"), kademe("10", "20", "2")));
    }

    private void assertInvalidChain(List<TarifeKademeRequest> kademeler) {
        when(tarifeRepository.findById(5L)).thenReturn(Optional.of(tarife()));

        assertThrows(
                BusinessException.class,
                () -> tarifeService.replaceKademeler(
                        5L, new TarifeKademeleriUpdateRequest(kademeler)
                )
        );

        verify(tarifeKademeRepository, never()).deleteByTarifeId(5L);
    }

    private TarifeKademeRequest kademe(String altLimit, String ustLimit, String birimFiyat) {
        return new TarifeKademeRequest(
                new BigDecimal(altLimit),
                ustLimit == null ? null : new BigDecimal(ustLimit),
                new BigDecimal(birimFiyat)
        );
    }

    private Tarife tarife() {
        return Tarife.builder()
                .id(5L)
                .ad("Konut")
                .aboneTipi(AboneTipi.KONUT)
                .gecerlilikBaslangic(LocalDate.of(2026, 1, 1))
                .sabitBedel(new BigDecimal("10.00"))
                .build();
    }
}
