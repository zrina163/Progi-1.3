package hr.fer.progi.ecosentry.korisnik;

import jakarta.validation.constraints.NotNull;

public final class KorisnikDto {

    private KorisnikDto() {}

    public record Detalji(Integer idKorisnik, String ime, String email, Uloga uloga, boolean blokiran) {
        public static Detalji od(Korisnik k) {
            return new Detalji(k.getIdKorisnik(), k.getIme(), k.getEmail(), k.getUloga(), k.isBlokiran());
        }
    }

    public record PromjenaBlokade(@NotNull Boolean blokiran) {}
}