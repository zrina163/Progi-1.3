package hr.fer.progi.ecosentry.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    GlobalExceptionHandler rukovatelj = new GlobalExceptionHandler();

    MockHttpServletRequest zahtjev(String putanja) {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", putanja);
        r.setRequestURI(putanja);
        return r;
    }

    @Test
    void responseStatusExceptionZadrzavaStatusIPoruku() {
        var e = new ResponseStatusException(HttpStatus.CONFLICT, "Prijava #17 nije u statusu Prijavljeno");

        var odgovor = rukovatelj.responseStatus(e, zahtjev("/api/udruga/akcije"));

        assertEquals(HttpStatus.CONFLICT, odgovor.getStatusCode());
        GreskaDto tijelo = odgovor.getBody();
        assertNotNull(tijelo);
        assertEquals(409, tijelo.status());
        assertEquals("Conflict", tijelo.greska());
        assertEquals("Prijava #17 nije u statusu Prijavljeno", tijelo.poruka());
        assertEquals("/api/udruga/akcije", tijelo.putanja());
        assertNull(tijelo.polja());
    }

    @Test
    void responseStatusExceptionBezRazlogaKoristiNazivStatusa() {
        var e = new ResponseStatusException(HttpStatus.NOT_FOUND);

        var odgovor = rukovatelj.responseStatus(e, zahtjev("/api/prijave/999"));

        assertEquals("Not Found", odgovor.getBody().poruka());
    }

    @Test
    void validacijaVracaPopisPolja() throws Exception {
        var parametar = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("primjer", String.class), 0);
        var rezultat = new BeanPropertyBindingResult(new Object(), "zahtjev");
        rezultat.addError(new FieldError("zahtjev", "sirina", "ne smije biti null"));
        rezultat.addError(new FieldError("zahtjev", "idKategorija", "ne smije biti null"));

        var odgovor = rukovatelj.validacija(new MethodArgumentNotValidException(parametar, rezultat),
                zahtjev("/api/prijave"));

        assertEquals(HttpStatus.BAD_REQUEST, odgovor.getStatusCode());
        GreskaDto tijelo = odgovor.getBody();
        assertNotNull(tijelo);
        assertEquals(2, tijelo.polja().size());
        assertEquals("ne smije biti null", tijelo.polja().get("sirina"));
        assertEquals("ne smije biti null", tijelo.polja().get("idKategorija"));
    }

    @Test
    void springovaMvcIznimkaZadrzavaSvojStatus() {
        var odgovor = rukovatelj.neocekivana(
                new HttpRequestMethodNotSupportedException("PUT"), zahtjev("/api/prijave"));

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, odgovor.getStatusCode());
        assertEquals(405, odgovor.getBody().status());
    }

    @Test
    void neocekivanaGreskaNeOtkrivaDetalje() {
        var odgovor = rukovatelj.neocekivana(
                new IllegalStateException("veza s bazom pukla na hostu 10.0.0.4"),
                zahtjev("/api/prijave"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, odgovor.getStatusCode());
        assertEquals("Dogodila se neočekivana greška", odgovor.getBody().poruka());
        assertFalse(odgovor.getBody().poruka().contains("10.0.0.4"));
    }

    @SuppressWarnings("unused")
    private void primjer(String vrijednost) {
    }
}