package hr.fer.progi.ecosentry.korisnik;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class KorisnikServiceTest {

    KorisnikRepository korisnici = mock(KorisnikRepository.class);

    KorisnikService servis;

    Korisnik redar;
    Korisnik meta;

    @BeforeEach
    void setUp() {
        servis = new KorisnikService(korisnici);

        // Korisnik nema setIdKorisnik (ID dodjeljuje baza), pa redara mockamo
        redar = mock(Korisnik.class);
        when(redar.getIdKorisnik()).thenReturn(1);

        meta = new Korisnik();          // GRADANIN, nije blokiran
        meta.setIme("Ana Anić");
        meta.setEmail("ana@example.com");

        when(korisnici.save(any(Korisnik.class))).thenAnswer(i -> i.getArgument(0));
        when(korisnici.findById(5)).thenReturn(Optional.of(meta));
    }

    // ---------- blokiranje ----------

    @Test
    void blokiranjePostavljaZastavicu() {
        KorisnikDto.Detalji detalji = servis.postaviBlokadu(5, true, redar);

        assertTrue(meta.isBlokiran());
        assertTrue(detalji.blokiran());
        verify(korisnici).save(meta);
    }

    @Test
    void deblokiranjeVracaZastavicuNaFalse() {
        meta.setBlokiran(true);

        KorisnikDto.Detalji detalji = servis.postaviBlokadu(5, false, redar);

        assertFalse(meta.isBlokiran());
        assertFalse(detalji.blokiran());
    }

    @Test
    void redarNeMozeBlokiratiSamSebe() {
        var e = assertThrows(ResponseStatusException.class,
                () -> servis.postaviBlokadu(1, true, redar));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(korisnici, never()).save(any());
    }

    @Test
    void drugiRedarSeNeMozeBlokirati() {
        meta.setUloga(Uloga.KOMUNALNI_REDAR);

        var e = assertThrows(ResponseStatusException.class,
                () -> servis.postaviBlokadu(5, true, redar));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertFalse(meta.isBlokiran());
        verify(korisnici, never()).save(any());
    }

    @Test
    void nepostojeciKorisnikDaje404() {
        when(korisnici.findById(99)).thenReturn(Optional.empty());

        var e = assertThrows(ResponseStatusException.class,
                () -> servis.postaviBlokadu(99, true, redar));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    // ---------- popis i pretraga ----------

    @Test
    void pretragaSeNormaliziraUUzorak() {
        when(korisnici.pretrazi("%ana%")).thenReturn(List.of(meta));

        var popis = servis.zaRedara(null, "  Ana  ");

        assertEquals(1, popis.size());
        assertEquals("ana@example.com", popis.get(0).email());
        verify(korisnici).pretrazi("%ana%");
    }

    @Test
    void praznaPretragaVracaSve() {
        when(korisnici.pretrazi("%%")).thenReturn(List.of(meta));

        assertEquals(1, servis.zaRedara(null, null).size());

        verify(korisnici).pretrazi("%%");
        verify(korisnici, never()).pretraziPoUlozi(any(), any());
    }

    @Test
    void filtarPoUloziKoristiDrugiUpit() {
        when(korisnici.pretraziPoUlozi(Uloga.EKO_UDRUGA, "%%")).thenReturn(List.of());

        servis.zaRedara(Uloga.EKO_UDRUGA, null);

        verify(korisnici).pretraziPoUlozi(Uloga.EKO_UDRUGA, "%%");
        verify(korisnici, never()).pretrazi(any());
    }
}