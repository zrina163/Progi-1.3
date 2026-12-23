package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import hr.fer.progi.ecosentry.obavijest.ObavijestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UdrugaServiceTest {

    UdrugaRepository udruge = mock(UdrugaRepository.class);
    KorisnikRepository korisnici = mock(KorisnikRepository.class);
    ObavijestService obavijesti = mock(ObavijestService.class);

    UdrugaService servis;

    Korisnik voditelj;
    Korisnik redar;
    UdrugaDto.Zahtjev zahtjev;

    @BeforeEach
    void setUp() {
        servis = new UdrugaService(udruge, korisnici, obavijesti);

        voditelj = new Korisnik();
        voditelj.setIme("Ana Anić");
        voditelj.setEmail("ana@example.com");

        redar = new Korisnik();
        redar.setUloga(Uloga.KOMUNALNI_REDAR);

        zahtjev = new UdrugaDto.Zahtjev("Zeleni Val", "12345", "Zagreb", "Čistimo obale");

        when(udruge.save(any(Udruga.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Udruga udrugaNaCekanju() {
        Udruga u = new Udruga();
        u.setKorisnik(voditelj);
        u.setNaziv("Zeleni Val");
        u.setRegistarskiBroj("12345");
        u.setRegija("Zagreb");
        return u;
    }

    @Test
    void zahtjevSeSpremaSaStatusomNaCekanju() {
        when(udruge.existsByKorisnikIdKorisnik(any())).thenReturn(false);

        UdrugaDto.Detalji detalji = servis.zatraziProfil(zahtjev, voditelj);

        ArgumentCaptor<Udruga> spremljena = ArgumentCaptor.forClass(Udruga.class);
        verify(udruge).save(spremljena.capture());
        assertEquals("Zeleni Val", spremljena.getValue().getNaziv());
        assertEquals("Zagreb", spremljena.getValue().getRegija());
        assertSame(voditelj, spremljena.getValue().getKorisnik());
        assertEquals(StatusOdobrenja.NA_CEKANJU, spremljena.getValue().getStatusOdobrenja());

        assertEquals(StatusOdobrenja.NA_CEKANJU, detalji.statusOdobrenja());
        assertFalse(detalji.potrebnaPonovnaPrijava());
        // uloga se ne mijenja prije odobrenja
        assertEquals(Uloga.GRADANIN, voditelj.getUloga());
    }

    @Test
    void drugiZahtjevIstogKorisnikaJeOdbijen() {
        when(udruge.existsByKorisnikIdKorisnik(any())).thenReturn(true);

        var e = assertThrows(ResponseStatusException.class,
                () -> servis.zatraziProfil(zahtjev, voditelj));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(udruge, never()).save(any());
    }

    @Test
    void redarNeMozeVoditiUdrugu() {
        var e = assertThrows(ResponseStatusException.class,
                () -> servis.zatraziProfil(zahtjev, redar));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(udruge, never()).save(any());
    }

    @Test
    void odobravanjePodizeVoditeljaUEkoUdrugu() {
        Udruga u = udrugaNaCekanju();
        when(udruge.nadjiSVoditeljem(7)).thenReturn(Optional.of(u));

        UdrugaDto.Detalji detalji = servis.odobri(7, redar);

        assertEquals(StatusOdobrenja.ODOBRENO, u.getStatusOdobrenja());
        assertEquals(Uloga.EKO_UDRUGA, voditelj.getUloga());
        verify(korisnici).save(voditelj);
        verify(obavijesti).posaljiOpcenitu(eq(voditelj), contains("odobren"));
        assertEquals(StatusOdobrenja.ODOBRENO, detalji.statusOdobrenja());
    }

    @Test
    void vecObradenZahtjevSeNeMozePrepisati() {
        Udruga u = udrugaNaCekanju();
        u.setStatusOdobrenja(StatusOdobrenja.ODBIJENO);
        when(udruge.nadjiSVoditeljem(7)).thenReturn(Optional.of(u));

        var e = assertThrows(ResponseStatusException.class, () -> servis.odobri(7, redar));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals(Uloga.GRADANIN, voditelj.getUloga());
        verifyNoInteractions(obavijesti);
    }

    @Test
    void nepostojecaUdrugaDaje404() {
        when(udruge.nadjiSVoditeljem(99)).thenReturn(Optional.empty());

        var e = assertThrows(ResponseStatusException.class, () -> servis.odobri(99, redar));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }


    @Test
    void odbijanjeNeMijenjaUloguIProsljedujeRazlog() {
        Udruga u = udrugaNaCekanju();
        when(udruge.nadjiSVoditeljem(7)).thenReturn(Optional.of(u));

        servis.odbij(7, "Registarski broj ne postoji u registru", redar);

        assertEquals(StatusOdobrenja.ODBIJENO, u.getStatusOdobrenja());
        assertEquals(Uloga.GRADANIN, voditelj.getUloga());
        verify(korisnici, never()).save(any());
        verify(obavijesti).posaljiOpcenitu(eq(voditelj), contains("Registarski broj ne postoji"));
    }


    @Test
    void odobrenaUdrugaSaZastarjelomUlogomTraziPonovnuPrijavu() {
        Udruga u = udrugaNaCekanju();
        u.setStatusOdobrenja(StatusOdobrenja.ODOBRENO);  
        when(udruge.findByKorisnikIdKorisnik(any())).thenReturn(Optional.of(u));

        assertTrue(servis.mojProfil(voditelj).potrebnaPonovnaPrijava());

        voditelj.setUloga(Uloga.EKO_UDRUGA);
        assertFalse(servis.mojProfil(voditelj).potrebnaPonovnaPrijava());
    }

    @Test
    void korisnikBezProfilaDaje404() {
        when(udruge.findByKorisnikIdKorisnik(any())).thenReturn(Optional.empty());

        var e = assertThrows(ResponseStatusException.class, () -> servis.mojProfil(voditelj));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }
}