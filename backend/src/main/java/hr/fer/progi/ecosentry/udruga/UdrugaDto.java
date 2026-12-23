package hr.fer.progi.ecosentry.udruga;

import hr.fer.progi.ecosentry.korisnik.Korisnik;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class UdrugaDto {

    private UdrugaDto() {}
    public record Zahtjev(
            @NotBlank @Size(max = 200) String naziv,
            @NotBlank @Size(max = 80) String registarskiBroj,
            @NotBlank @Size(max = 120) String regija,
            @Size(max = 2000) String opis
    ) {}

    public record Odbijanje(@NotBlank @Size(max = 400) String razlog) {}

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
                    u.getStatusOdobrenja() == StatusOdobrenja.ODOBRENO
                            && voditelj.getUloga() != Uloga.EKO_UDRUGA;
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
}