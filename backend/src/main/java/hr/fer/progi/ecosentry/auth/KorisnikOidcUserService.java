package hr.fer.progi.ecosentry.auth;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class KorisnikOidcUserService extends OidcUserService {

    private final KorisnikRepository korisnici;
    private final Set<String> pocetniRedari;

    public KorisnikOidcUserService(KorisnikRepository korisnici,
                                   @Value("${app.pocetni-redari:}") List<String> pocetniRedari) {
        this.korisnici = korisnici;
        this.pocetniRedari = pocetniRedari.stream()
                .filter(e -> e != null && !e.isBlank())
                .map(e -> e.trim().toLowerCase())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser google = super.loadUser(request);

        Korisnik k = korisnici.findByOidcSub(google.getSubject()).orElseGet(() -> {
            Korisnik novi = new Korisnik();
            novi.setOidcSub(google.getSubject());
            return novi;
        });
        k.setIme(google.getFullName());
        k.setEmail(google.getEmail());
        dodijeliPocetnuUlogu(k);
        korisnici.save(k);

        if (k.isBlokiran()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("korisnik_blokiran"), "Korisnički račun je blokiran");
        }

        var ovlasti = List.of(new SimpleGrantedAuthority("ROLE_" + k.getUloga().name()));
        return new DefaultOidcUser(ovlasti, google.getIdToken(), google.getUserInfo(), "sub");
    }

    void dodijeliPocetnuUlogu(Korisnik k) {
        if (k.getUloga() != Uloga.GRADANIN || k.getEmail() == null) {
            return;
        }
        if (pocetniRedari.contains(k.getEmail().trim().toLowerCase())) {
            k.setUloga(Uloga.KOMUNALNI_REDAR);
        }
    }
}