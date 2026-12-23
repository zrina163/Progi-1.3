package hr.fer.progi.ecosentry.auth;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class KorisnikOidcUserServiceTest {

    KorisnikRepository korisnici = mock(KorisnikRepository.class);

    KorisnikOidcUserService servis(String... pocetniRedari) {
        return new KorisnikOidcUserService(korisnici, List.of(pocetniRedari));
    }

    Korisnik korisnik(String email, Uloga uloga) {
        Korisnik k = new Korisnik();
        k.setEmail(email);
        k.setUloga(uloga);
        return k;
    }

    @Test
    void adresaSPopisaPostajeKomunalniRedar() {
        Korisnik k = korisnik("redar@grad.hr", Uloga.GRADANIN);

        servis("redar@grad.hr").dodijeliPocetnuUlogu(k);

        assertEquals(Uloga.KOMUNALNI_REDAR, k.getUloga());
    }

    @Test
    void velikaIMalaSlovaIRazmaciNeSmetaju() {
        Korisnik k = korisnik("Redar@Grad.HR", Uloga.GRADANIN);

        servis(" redar@grad.hr ", "drugi@grad.hr").dodijeliPocetnuUlogu(k);

        assertEquals(Uloga.KOMUNALNI_REDAR, k.getUloga());
    }

    @Test
    void adresaIzvanPopisaOstajeGradanin() {
        Korisnik k = korisnik("netko@example.com", Uloga.GRADANIN);

        servis("redar@grad.hr").dodijeliPocetnuUlogu(k);

        assertEquals(Uloga.GRADANIN, k.getUloga());
    }

    @Test
    void voditeljUdrugeZadrzavaSvojuUlogu() {
        Korisnik k = korisnik("redar@grad.hr", Uloga.EKO_UDRUGA);

        servis("redar@grad.hr").dodijeliPocetnuUlogu(k);

        assertEquals(Uloga.EKO_UDRUGA, k.getUloga());
    }

    @Test
    void praznaKonfiguracijaNistaNeMijenja() {
        Korisnik k = korisnik("netko@example.com", Uloga.GRADANIN);

        servis("", "   ").dodijeliPocetnuUlogu(k);

        assertEquals(Uloga.GRADANIN, k.getUloga());
    }

    @Test
    void korisnikBezEmailaNeRusiPrijavu() {
        Korisnik k = korisnik(null, Uloga.GRADANIN);

        assertDoesNotThrow(() -> servis("redar@grad.hr").dodijeliPocetnuUlogu(k));
        assertEquals(Uloga.GRADANIN, k.getUloga());
    }
}