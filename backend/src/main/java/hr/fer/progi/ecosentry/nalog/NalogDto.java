package hr.fer.progi.ecosentry.nalog;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** DTO-ovi za komunalne tvrtke i službene naloge. */
public final class NalogDto {

    private NalogDto() {}

    public record Tvrtka(Integer idTvrtka, String nazivTvrtke, String email) {
        public static Tvrtka od(KomunalnaTvrtka t) {
            return new Tvrtka(t.getIdTvrtka(), t.getNazivTvrtke(), t.getEmail());
        }
    }

    public record NovaTvrtka(
            @NotBlank @Size(max = 200) String nazivTvrtke,
            @Email @Size(max = 255) String email) {}

    /** Redar izdaje nalog: bira tvrtku i opisuje što treba napraviti. */
    public record Izdavanje(
            @NotNull Integer idTvrtka,
            @Size(max = 2000) String opis) {}

    public record PromjenaStatusa(@NotNull StatusNaloga status) {}

    public record Detalji(
            Integer idNalog,
            Integer idPrijava,
            String adresaPrijave,
            Tvrtka tvrtka,
            String opis,
            StatusNaloga status,
            Instant datumIzdavanja) {

        public static Detalji od(SluzbeniNalog n) {
            return new Detalji(
                    n.getIdNalog(),
                    n.getPrijava().getIdPrijava(),
                    n.getPrijava().getAdresa(),
                    Tvrtka.od(n.getTvrtka()),
                    n.getOpis(),
                    n.getStatus(),
                    n.getDatumIzdavanja());
        }
    }
}