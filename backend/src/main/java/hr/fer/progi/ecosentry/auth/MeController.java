package hr.fer.progi.ecosentry.auth;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.korisnik.KorisnikService;
import hr.fer.progi.ecosentry.korisnik.TrenutniKorisnik;
import hr.fer.progi.ecosentry.obavijest.ObavijestRepository;
import hr.fer.progi.ecosentry.udruga.Udruga;
import hr.fer.progi.ecosentry.udruga.UdrugaDto;
import hr.fer.progi.ecosentry.udruga.UdrugaRepository;
import hr.fer.progi.ecosentry.udruga.StatusOdobrenja;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@RestController
@RequestMapping("/api")
public class MeController {

    public record MeDto(Integer id, String ime, String email, String uloga,
                        StatusOdobrenja statusUdruge,
                        boolean potrebnaPonovnaPrijava,
                        long brojNeprocitanih) {}

    private final KorisnikRepository korisnici;
    private final UdrugaRepository udruge;
    private final ObavijestRepository obavijesti;
    private final KorisnikService korisnikService;
    private final TrenutniKorisnik trenutni;

    public MeController(KorisnikRepository korisnici,
                        UdrugaRepository udruge,
                        ObavijestRepository obavijesti,
                        KorisnikService korisnikService,
                        TrenutniKorisnik trenutni) {
        this.korisnici = korisnici;
        this.udruge = udruge;
        this.obavijesti = obavijesti;
        this.korisnikService = korisnikService;
        this.trenutni = trenutni;
    }

    @GetMapping("/me")
    public MeDto me(@AuthenticationPrincipal OidcUser user, CsrfToken csrf) {
        csrf.getToken(); 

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

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisiProfil(@AuthenticationPrincipal OidcUser user,
                             HttpServletRequest zahtjev,
                             HttpServletResponse odgovor) {
        korisnikService.obrisiProfil(trenutni.dohvati(user));
        new SecurityContextLogoutHandler().logout(zahtjev, odgovor,
                SecurityContextHolder.getContext().getAuthentication());
    }
}