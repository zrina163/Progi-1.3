package hr.fer.progi.ecosentry.korisnik;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Upravljanje korisnicima - samo KOMUNALNI_REDAR.
 *
 *   GET   /api/redar/korisnici?uloga=GRADANIN&pretraga=ana
 *   PATCH /api/redar/korisnici/{id}/blokiran   - {"blokiran": true}
 */
@RestController
@RequestMapping("/api/redar/korisnici")
@PreAuthorize("hasRole('KOMUNALNI_REDAR')")
public class RedarKorisnikController {

    private final KorisnikService korisnikService;
    private final TrenutniKorisnik trenutni;

    public RedarKorisnikController(KorisnikService korisnikService, TrenutniKorisnik trenutni) {
        this.korisnikService = korisnikService;
        this.trenutni = trenutni;
    }

    @GetMapping
    public List<KorisnikDto.Detalji> popis(@RequestParam(required = false) Uloga uloga,
                                           @RequestParam(required = false) String pretraga) {
        return korisnikService.zaRedara(uloga, pretraga);
    }

    @PatchMapping("/{id}/blokiran")
    public KorisnikDto.Detalji blokiran(@PathVariable Integer id,
                                        @Valid @RequestBody KorisnikDto.PromjenaBlokade zahtjev,
                                        @AuthenticationPrincipal OidcUser user) {
        return korisnikService.postaviBlokadu(id, zahtjev.blokiran(), trenutni.dohvati(user));
    }
}