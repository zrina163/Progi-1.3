package hr.fer.progi.ecosentry.config;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GreskaDto(
        Instant vrijeme,
        int status,
        String greska,
        String poruka,
        String putanja,
        Map<String, String> polja) {

    public static GreskaDto od(int status, String greska, String poruka, String putanja) {
        return new GreskaDto(Instant.now(), status, greska, poruka, putanja, null);
    }

    public static GreskaDto sPoljima(int status, String greska, String poruka,
                                     String putanja, Map<String, String> polja) {
        return new GreskaDto(Instant.now(), status, greska, poruka, putanja, polja);
    }
}