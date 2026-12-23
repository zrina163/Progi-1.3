package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.KorisnikRepository;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import hr.fer.progi.ecosentry.obavijest.ObavijestService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UdrugaService {

    private final UdrugaRepository udruge;
    private final KorisnikRepository korisnici;
    private final ObavijestService obavijesti;

    public UdrugaService(UdrugaRepository udruge,
                         KorisnikRepository korisnici,
                         ObavijestService obavijesti) {
        this.udruge = udruge;
        this.korisnici = korisnici;
        this.obavijesti = obavijesti;
    }

    public Udruga mojaOdobrenaUdruga(Korisnik korisnik){
        Udruga u = udruge.findByKorisnikIdKorisnik(korisnik.getIdKorisnik())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Nemate profil udruge"));
        if (u.getStatusOdobrenja() != StatusOdobrenja.ODOBRENO){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Profil udruge još nije odobren");
        }
        return u;
    }

    @Transactional
    public UdrugaDto.Detalji zatraziProfil(UdrugaDto.Zahtjev zahtjev, Korisnik korisnik) {
        if (korisnik.getUloga() == Uloga.KOMUNALNI_REDAR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Komunalni redar ne može voditi udrugu");
        }
        if (udruge.existsByKorisnikIdKorisnik(korisnik.getIdKorisnik())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Već ste poslali zahtjev za profil udruge");
        }

        Udruga u = new Udruga();
        u.setKorisnik(korisnik);
        u.setNaziv(zahtjev.naziv());
        u.setRegistarskiBroj(zahtjev.registarskiBroj());
        u.setRegija(zahtjev.regija());
        u.setOpis(zahtjev.opis());
        // statusOdobrenja ostaje NA_CEKANJU (početna vrijednost u entitetu)

        return UdrugaDto.Detalji.od(udruge.save(u));
    }

    /** Status vlastitog zahtjeva. 404 ako korisnik nikad nije poslao zahtjev. */
    @Transactional(readOnly = true)
    public UdrugaDto.Detalji mojProfil(Korisnik korisnik) {
        Udruga u = udruge.findByKorisnikIdKorisnik(korisnik.getIdKorisnik())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nemate profil udruge"));
        return UdrugaDto.Detalji.od(u);
    }

    @Transactional(readOnly = true)
    public List<UdrugaDto.Detalji> zaRedara(StatusOdobrenja status) {
        List<Udruga> popis = (status == null)
                ? udruge.sveZaRedara()
                : udruge.zaRedaraPoStatusu(status);
        return popis.stream().map(UdrugaDto.Detalji::od).toList();
    }

    @Transactional
    public UdrugaDto.Detalji odobri(Integer idUdruga, Korisnik redar) {
        Udruga u = naCekanju(idUdruga);
        u.setStatusOdobrenja(StatusOdobrenja.ODOBRENO);

        Korisnik voditelj = u.getKorisnik();
        if (voditelj.getUloga() == Uloga.GRADANIN) {
            voditelj.setUloga(Uloga.EKO_UDRUGA);
            korisnici.save(voditelj);
        }

        obavijesti.posaljiOpcenitu(voditelj, "Profil udruge \"" + u.getNaziv()
                + "\" je odobren. Odjavite se i ponovno prijavite kako bi nove ovlasti počele vrijediti.");

        return UdrugaDto.Detalji.od(udruge.save(u));
    }

    @Transactional
    public UdrugaDto.Detalji odbij(Integer idUdruga, String razlog, Korisnik redar) {
        Udruga u = naCekanju(idUdruga);
        u.setStatusOdobrenja(StatusOdobrenja.ODBIJENO);

        obavijesti.posaljiOpcenitu(u.getKorisnik(), "Zahtjev za profil udruge \""
                + u.getNaziv() + "\" je odbijen. Razlog: " + razlog);

        return UdrugaDto.Detalji.od(udruge.save(u));
    }

    private Udruga naCekanju(Integer idUdruga) {
        Udruga u = udruge.nadjiSVoditeljem(idUdruga)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Udruga " + idUdruga + " ne postoji"));
        if (u.getStatusOdobrenja() != StatusOdobrenja.NA_CEKANJU) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Zahtjev je već obrađen (" + u.getStatusOdobrenja() + ")");
        }
        return u;
    }
}