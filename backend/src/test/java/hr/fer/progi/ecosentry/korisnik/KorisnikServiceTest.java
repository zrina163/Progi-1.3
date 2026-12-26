package hr.fer.progi.ecosentry.korisnik;

import hr.fer.progi.ecosentry.akcija.AkcijaCiscenjaRepository;
import hr.fer.progi.ecosentry.akcija.StatusAkcije;
import hr.fer.progi.ecosentry.auth.GoogleToken;
import hr.fer.progi.ecosentry.auth.GoogleTokenRepository;
import hr.fer.progi.ecosentry.obavijest.ObavijestRepository;
import hr.fer.progi.ecosentry.udruga.Udruga;
import hr.fer.progi.ecosentry.udruga.UdrugaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class KorisnikServiceTest {

    KorisnikRepository korisnici = mock(KorisnikRepository.class);
    UdrugaRepository udruge = mock(UdrugaRepository.class);
    AkcijaCiscenjaRepository akcije = mock(AkcijaCiscenjaRepository.class);
    ObavijestRepository obavijesti = mock(ObavijestRepository.class);
    GoogleTokenRepository googleTokeni = mock(GoogleTokenRepository.class);

    KorisnikService servis;

    Korisnik redar;
    Korisnik meta;

    @BeforeEach
    void setUp() {
        servis = new KorisnikService(korisnici, udruge, akcije, obavijesti, googleTokeni);

        // Korisnik nema setIdKorisnik (ID dodjeljuje baza), pa redara mockamo
        redar = mock(Korisnik.class);
        when(redar.getIdKorisnik()).thenReturn(1);

        meta = new Korisnik();          // GRADANIN, nije blokiran
        meta.setIme("Ana Anić");
        meta.setEmail("ana@example.com");
        meta.setOidcSub("google-sub-123");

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

    // ---------- brisanje profila (#73) ----------

    /** Udruga s idUdruga 3; entitet nema setter za ID, pa ga mockamo. */
    private Udruga udrugaKorisnika() {
        Udruga u = mock(Udruga.class);
        when(u.getIdUdruga()).thenReturn(3);
        when(udruge.findByKorisnikIdKorisnik(any())).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void brisanjeAnonimiziraOsobnePodatke() {
        servis.obrisiProfil(meta);

        assertNull(meta.getIme());
        assertNull(meta.getEmail());
        assertTrue(meta.isObrisan());
        assertTrue(meta.getOidcSub().startsWith("obrisan-"));
        assertNotEquals("google-sub-123", meta.getOidcSub());
        verify(korisnici).save(meta);
    }

    @Test
    void brisanjeBriseObavijestiKorisnika() {
        servis.obrisiProfil(meta);

        verify(obavijesti).deleteByKorisnikIdKorisnik(any());
    }

    @Test
    void googleTokenSeBriseIFlushaPrijeIzmjeneOidcSub() {
        // FK GOOGLE_TOKEN -> KORISNIK.oidcSub nema ON UPDATE CASCADE: bez flusha prije
        // spremanja korisnika JPA bi prvo poslao UPDATE i pao na referencijalni integritet
        GoogleToken token = new GoogleToken();
        when(googleTokeni.findById("google-sub-123")).thenReturn(Optional.of(token));

        servis.obrisiProfil(meta);

        InOrder redoslijed = inOrder(googleTokeni, korisnici);
        redoslijed.verify(googleTokeni).delete(token);
        redoslijed.verify(googleTokeni).flush();
        redoslijed.verify(korisnici).save(meta);
    }

    @Test
    void brisanjeProlaziIKadKorisnikNemaGoogleToken() {
        when(googleTokeni.findById("google-sub-123")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> servis.obrisiProfil(meta));

        verify(googleTokeni, never()).delete(any());
        verify(korisnici).save(meta);
    }

    @Test
    void brisanjeJeOdbijenoDokUdrugaImaAktivnuAkciju() {
        udrugaKorisnika();
        when(akcije.existsByUdrugaIdUdrugaAndStatusIn(eq(3), any())).thenReturn(true);

        var e = assertThrows(ResponseStatusException.class, () -> servis.obrisiProfil(meta));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals("Ana Anić", meta.getIme());
        assertFalse(meta.isObrisan());
        verify(korisnici, never()).save(any());
        verifyNoInteractions(googleTokeni, obavijesti);
    }

    @Test
    void brisanjeProlaziKadUdrugaNemaAktivnihAkcija() {
        udrugaKorisnika();
        when(akcije.existsByUdrugaIdUdrugaAndStatusIn(eq(3), any())).thenReturn(false);

        servis.obrisiProfil(meta);

        assertTrue(meta.isObrisan());
        verify(korisnici).save(meta);
    }

    @Test
    void provjeravajuSeSamoNezavrseneAkcije() {
        udrugaKorisnika();

        servis.obrisiProfil(meta);

        // završene i otkazane akcije ne smiju sprječavati brisanje
        verify(akcije).existsByUdrugaIdUdrugaAndStatusIn(3,
                Set.of(StatusAkcije.PLANIRANA, StatusAkcije.ODGODENA));
    }
}