package hr.fer.progi.ecosentry.korisnik;

import hr.fer.progi.ecosentry.akcija.AkcijaCiscenjaRepository;
import hr.fer.progi.ecosentry.akcija.StatusAkcije;
import hr.fer.progi.ecosentry.auth.GoogleTokenRepository;
import hr.fer.progi.ecosentry.obavijest.ObavijestRepository;
import hr.fer.progi.ecosentry.udruga.Udruga;
import hr.fer.progi.ecosentry.udruga.UdrugaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class KorisnikService {

    // aktivne akcije koje sprjecavaju brisanje profila udruge
    private static final Set<StatusAkcije> AKTIVNE_AKCIJE =
            Set.of(StatusAkcije.PLANIRANA, StatusAkcije.ODGODENA);

    private final KorisnikRepository korisnici;
    private final UdrugaRepository udruge;
    private final AkcijaCiscenjaRepository akcije;
    private final ObavijestRepository obavijesti;
    private final GoogleTokenRepository googleTokeni;

    public KorisnikService(KorisnikRepository korisnici,
                           UdrugaRepository udruge,
                           AkcijaCiscenjaRepository akcije,
                           ObavijestRepository obavijesti,
                           GoogleTokenRepository googleTokeni) {
        this.korisnici = korisnici;
        this.udruge = udruge;
        this.akcije = akcije;
        this.obavijesti = obavijesti;
        this.googleTokeni = googleTokeni;
    }

    // pretraga redara i udruga po imenu ili mailu ili imenu udruge ili broju udruge
    @Transactional(readOnly = true)
    public List<KorisnikDto.Detalji> zaRedara(Uloga uloga, String pretraga) {
        String uzorak = uzorak(pretraga);
        List<Korisnik> popis = (uloga == null)
                ? korisnici.pretrazi(uzorak)
                : korisnici.pretraziPoUlozi(uloga, uzorak);
        return popis.stream().map(KorisnikDto.Detalji::od).toList();
    }

    // blokiranje i odblokiranje korisnika
    @Transactional
    public KorisnikDto.Detalji postaviBlokadu(Integer idKorisnik, boolean blokiran, Korisnik redar) {
        if (idKorisnik.equals(redar.getIdKorisnik())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ne možete blokirati sami sebe");
        }

        Korisnik meta = korisnici.findById(idKorisnik)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Korisnik " + idKorisnik + " ne postoji"));

        if (meta.getUloga() == Uloga.KOMUNALNI_REDAR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Komunalni redar se ne može blokirati");
        }

        meta.setBlokiran(blokiran);
        return KorisnikDto.Detalji.od(korisnici.save(meta));
    }

    // brisanje profila 
    @Transactional
    public void obrisiProfil(Korisnik korisnik) {
        Optional<Udruga> udruga = udruge.findByKorisnikIdKorisnik(korisnik.getIdKorisnik());
        if (udruga.isPresent()
                && akcije.existsByUdrugaIdUdrugaAndStatusIn(udruga.get().getIdUdruga(), AKTIVNE_AKCIJE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Udruga ima akciju u tijeku. Otkažite ili završite akciju prije brisanja profila.");
        }

        // TODO: otkazati sudjelovanja na akcijama (#85, tablica SUDJELOVANJE još nema entitet)

        googleTokeni.findById(korisnik.getOidcSub()).ifPresent(googleTokeni::delete);
        googleTokeni.flush();

        obavijesti.deleteByKorisnikIdKorisnik(korisnik.getIdKorisnik());

        korisnik.setIme(null);
        korisnik.setEmail(null);

        korisnik.setOidcSub("obrisan-" + UUID.randomUUID());
        korisnik.setObrisan(true);
        korisnici.save(korisnik);
    }

    private static String uzorak(String pretraga) {
        String ocisceno = (pretraga == null) ? "" : pretraga.trim().toLowerCase();
        return "%" + ocisceno + "%";
    }
}