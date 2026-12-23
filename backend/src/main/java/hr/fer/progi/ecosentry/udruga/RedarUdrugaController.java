package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.TrenutniKorisnik;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/redar/udruge")
@PreAuthorize("hasRole('KOMUNALNI_REDAR')")
public class RedarUdrugaController {

    private final UdrugaService udrugaService;
    private final TrenutniKorisnik trenutni;

    public RedarUdrugaController(UdrugaService udrugaService, TrenutniKorisnik trenutni) {
        this.udrugaService = udrugaService;
        this.trenutni = trenutni;
    }

    @GetMapping
    public List<UdrugaDto.Detalji> popis(@RequestParam(required = false) StatusOdobrenja status) {
        return udrugaService.zaRedara(status);
    }

    @PostMapping("/{id}/odobri")
    public UdrugaDto.Detalji odobri(@PathVariable Integer id,
                                    @AuthenticationPrincipal OidcUser user) {
        return udrugaService.odobri(id, trenutni.dohvati(user));
    }

    @PostMapping("/{id}/odbij")
    public UdrugaDto.Detalji odbij(@PathVariable Integer id,
                                   @Valid @RequestBody UdrugaDto.Odbijanje zahtjev,
                                   @AuthenticationPrincipal OidcUser user) {
        return udrugaService.odbij(id, zahtjev.razlog(), trenutni.dohvati(user));
    }
}