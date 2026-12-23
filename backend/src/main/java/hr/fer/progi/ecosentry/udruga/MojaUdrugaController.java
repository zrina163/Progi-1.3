package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.TrenutniKorisnik;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/udruga")
public class MojaUdrugaController {

    private final UdrugaService udrugaService;
    private final TrenutniKorisnik trenutni;

    public MojaUdrugaController(UdrugaService udrugaService, TrenutniKorisnik trenutni) {
        this.udrugaService = udrugaService;
        this.trenutni = trenutni;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UdrugaDto.Detalji zatrazi(@Valid @RequestBody UdrugaDto.Zahtjev zahtjev,
                                     @AuthenticationPrincipal OidcUser user) {
        return udrugaService.zatraziProfil(zahtjev, trenutni.dohvati(user));
    }

    @GetMapping
    public UdrugaDto.Detalji moj(@AuthenticationPrincipal OidcUser user) {
        return udrugaService.mojProfil(trenutni.dohvati(user));
    }
}