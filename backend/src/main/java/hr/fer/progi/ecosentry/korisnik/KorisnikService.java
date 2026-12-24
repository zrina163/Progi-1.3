package hr.fer.progi.ecosentry.korisnik;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class KorisnikService {

    private final KorisnikRepository korisnici;

    public KorisnikService(KorisnikRepository korisnici) {
        this.korisnici = korisnici;
    }

    /** Popis za redara, s opcionalnim filtrom po ulozi i pretragom po imenu ili e-mailu. */
    @Transactional(readOnly = true)
    public List<KorisnikDto.Detalji> zaRedara(Uloga uloga, String pretraga) {
        String uzorak = uzorak(pretraga);
        List<Korisnik> popis = (uloga == null)
                ? korisnici.pretrazi(uzorak)
                : korisnici.pretraziPoUlozi(uloga, uzorak);
        return popis.stream().map(KorisnikDto.Detalji::od).toList();
    }

    /**
     * Blokira ili deblokira korisnika.
     *
     * Blokadu ne prati obavijest: blokiran korisnik se ne može prijaviti
     * (KorisnikOidcUserService baca iznimku), pa je ne bi imao gdje pročitati.
     * Za razliku od uloge, blokada vrijedi odmah i za već otvorene sesije, jer je
     * TrenutniKorisnik.dohvati provjerava pri svakom zahtjevu.
     */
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

    /** Prazna pretraga postaje "%%", pa upit nikad ne dobije null. */
    private static String uzorak(String pretraga) {
        String ocisceno = (pretraga == null) ? "" : pretraga.trim().toLowerCase();
        return "%" + ocisceno + "%";
    }
}