package hr.fer.progi.ecosentry;

import hr.fer.progi.ecosentry.akcija.StatusAkcije;
import hr.fer.progi.ecosentry.korisnik.Uloga;
import hr.fer.progi.ecosentry.prijava.Fotografija;
import hr.fer.progi.ecosentry.prijava.StatusPrijave;
import hr.fer.progi.ecosentry.sanacija.StatusPotvrde;
import hr.fer.progi.ecosentry.udruga.StatusOdobrenja;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ShemaEnumTest {

    private static final String SHEMA = ucitajShemu();

    @Test
    void statusAkcijeOdgovaraShemi() {
        assertEquals(dozvoljene("AKCIJA_CISCENJA", "status"), nazivi(StatusAkcije.values()));
    }

    @Test
    void statusPotvrdeOdgovaraShemi() {
        assertEquals(dozvoljene("POTVRDA_SANACIJE", "status"), nazivi(StatusPotvrde.values()));
    }

    @Test
    void statusPrijaveOdgovaraShemi() {
        assertEquals(dozvoljene("PRIJAVA", "status"), nazivi(StatusPrijave.values()));
    }

    @Test
    void ulogaOdgovaraShemi() {
        assertEquals(dozvoljene("KORISNIK", "uloga"), nazivi(Uloga.values()));
    }

    @Test
    void statusOdobrenjaOdgovaraShemi() {
        assertEquals(dozvoljene("UDRUGA", "statusOdobrenja"), nazivi(StatusOdobrenja.values()));
    }

    @Test
    void tipFotografijeOdgovaraShemi() {
        assertEquals(dozvoljene("FOTOGRAFIJA", "tip"), nazivi(Fotografija.Tip.values()));
    }

    private static Set<String> nazivi(Enum<?>[] vrijednosti) {
        return Arrays.stream(vrijednosti).map(Enum::name)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Set<String> dozvoljene(String tablica, String stupac) {
        String blok = blokTablice(tablica);
        Matcher m = Pattern.compile(
                        "CHECK\\s*\\(\\s*" + Pattern.quote(stupac) + "\\s+IN\\s*\\(([^)]*)\\)",
                        Pattern.CASE_INSENSITIVE)
                .matcher(blok);
        assertTrue(m.find(), "Tablica " + tablica + " nema CHECK nad stupcem " + stupac);

        Set<String> vrijednosti = new LinkedHashSet<>();
        Matcher v = Pattern.compile("'([^']*)'").matcher(m.group(1));
        while (v.find()) {
            vrijednosti.add(v.group(1));
        }
        assertFalse(vrijednosti.isEmpty(), "Prazan CHECK za " + tablica + "." + stupac);
        return vrijednosti;
    }

    private static String blokTablice(String tablica) {
        Matcher m = Pattern.compile("CREATE\\s+TABLE\\s+" + Pattern.quote(tablica) + "\\b",
                Pattern.CASE_INSENSITIVE).matcher(SHEMA);
        assertTrue(m.find(), "Shema nema tablicu " + tablica);
        int kraj = SHEMA.indexOf(");", m.end());
        assertTrue(kraj > 0, "Nije pronađen kraj definicije tablice " + tablica);
        return SHEMA.substring(m.end(), kraj);
    }

    private static String ucitajShemu() {
        Path direktorij = Path.of("").toAbsolutePath();
        for (int i = 0; i < 4 && direktorij != null; i++, direktorij = direktorij.getParent()) {
            Path datoteka = direktorij.resolve("db").resolve("ecosentry_baza.sql");
            if (Files.isRegularFile(datoteka)) {
                try {
                    return Files.readString(datoteka);
                } catch (IOException e) {
                    throw new IllegalStateException("Ne mogu pročitati " + datoteka, e);
                }
            }
        }
        throw new IllegalStateException("Nije pronađen db/ecosentry_baza.sql iz " + Path.of("").toAbsolutePath());
    }
}