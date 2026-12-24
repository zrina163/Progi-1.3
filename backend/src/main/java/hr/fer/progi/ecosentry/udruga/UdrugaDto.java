package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTO-ovi za profil udruge (sve na jednom mjestu radi preglednosti). */
public final class UdrugaDto {

    private UdrugaDto() {}

    /** Građanin traži profil udruge. Duljine prate db/ecosentry_baza.sql. */
    public record Zahtjev(
            @NotBlank @Size(max = 200) String naziv,
            @NotBlank @Size(max = 80) String registarskiBroj,
            @NotBlank @Size(max = 120) String regija,
            @Size(max = 2000) String opis
    ) {}

    /** Redar odbija zahtjev; razlog ide udruzi kao obavijest. */
    public record Odbijanje(@NotBlank @Size(max = 400) String razlog) {}

    /**
     * Profil udruge.
     *
     * potrebnaPonovnaPrijava: udruga je odobrena, ali voditelj u bazi još nema ulogu
     * EKO_UDRUGA, ili ju ima a sesija mu je starija od odobrenja. Ovlasti se grade pri
     * prijavi (KorisnikOidcUserService), pa se promjena uloge vidi tek nakon ponovne
     * prijave. Frontend na temelju ove zastavice ispisuje poruku umjesto da korisnik
     * dobije 403 bez objašnjenja.
     */
    public record Detalji(
            Integer idUdruga,
            String naziv,
            String registarskiBroj,
            String regija,
            String opis,
            StatusOdobrenja statusOdobrenja,
            String voditelj,
            String emailVoditelja,
            boolean potrebnaPonovnaPrijava
    ) {
        public static Detalji od(Udruga u) {
            Korisnik voditelj = u.getKorisnik();
            boolean cekaPonovnuPrijavu =
                    trebaPonovnuPrijavu(u.getStatusOdobrenja(), voditelj.getUloga());
            return new Detalji(
                    u.getIdUdruga(),
                    u.getNaziv(),
                    u.getRegistarskiBroj(),
                    u.getRegija(),
                    u.getOpis(),
                    u.getStatusOdobrenja(),
                    voditelj.getIme(),
                    voditelj.getEmail(),
                    cekaPonovnuPrijavu
            );
        }
    }

    /**
     * Udruga je odobrena, ali voditelj u bazi još nema ulogu EKO_UDRUGA - znači da mu
     * sesija zaostaje za bazom i da se mora ponovno prijaviti.
     *
     * Pravilo stoji na jednom mjestu jer ga koriste i profil udruge i /api/me.
     */
    public static boolean trebaPonovnuPrijavu(StatusOdobrenja status, Uloga uloga) {
        return status == StatusOdobrenja.ODOBRENO && uloga != Uloga.EKO_UDRUGA;
    }
}
