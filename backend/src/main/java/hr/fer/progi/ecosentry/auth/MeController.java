package hr.fer.progi.ecosentry.auth;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.obavijest.ObavijestRepository;
import hr.fer.progi.ecosentry.udruga.Udruga;
import hr.fer.progi.ecosentry.udruga.UdrugaDto;
import hr.fer.progi.ecosentry.udruga.UdrugaRepository;
import hr.fer.progi.ecosentry.udruga.StatusOdobrenja;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@RestController
@RequestMapping("/api")
public class MeController {

    /**
     * Postojeća polja (id, ime, email, uloga) ostaju nepromijenjena, nova su dodana
     * na kraj - frontend koji ih ne poznaje radi i dalje.
     *
     * statusUdruge je null ako korisnik nikad nije poslao zahtjev za profil udruge.
     * potrebnaPonovnaPrijava je true kad je udruga odobrena, a uloga u sesiji zaostaje.
     */
    public record MeDto(Integer id, String ime, String email, String uloga,
                        StatusOdobrenja statusUdruge,
                        boolean potrebnaPonovnaPrijava,
                        long brojNeprocitanih) {}

    private final KorisnikRepository korisnici;
    private final UdrugaRepository udruge;
    private final ObavijestRepository obavijesti;

    public MeController(KorisnikRepository korisnici,
                        UdrugaRepository udruge,
                        ObavijestRepository obavijesti) {
        this.korisnici = korisnici;
        this.udruge = udruge;
        this.obavijesti = obavijesti;
    }

    @GetMapping("/me")
    public MeDto me(@AuthenticationPrincipal OidcUser user, CsrfToken csrf) {
        csrf.getToken(); // postavlja XSRF-TOKEN cookie za frontend

        Korisnik k = korisnici.findByOidcSub(user.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        Optional<Udruga> udruga = udruge.findByKorisnikIdKorisnik(k.getIdKorisnik());
        StatusOdobrenja statusUdruge = udruga.map(Udruga::getStatusOdobrenja).orElse(null);

        return new MeDto(
                k.getIdKorisnik(),
                k.getIme(),
                k.getEmail(),
                k.getUloga().name(),
                statusUdruge,
                UdrugaDto.trebaPonovnuPrijavu(statusUdruge, k.getUloga()),
                obavijesti.countByKorisnikIdKorisnikAndProcitanaFalse(k.getIdKorisnik())
        );
    }
}