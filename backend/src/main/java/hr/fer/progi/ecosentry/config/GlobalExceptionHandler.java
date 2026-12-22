package hr.fer.progi.ecosentry.config;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<GreskaDto> responseStatus(ResponseStatusException e, HttpServletRequest zahtjev) {
        HttpStatusCode status = e.getStatusCode();
        String poruka = e.getReason() != null ? e.getReason() : nazivStatusa(status);
        return ResponseEntity.status(status)
                .body(GreskaDto.od(status.value(), nazivStatusa(status), poruka, zahtjev.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GreskaDto> validacija(MethodArgumentNotValidException e, HttpServletRequest zahtjev) {
        Map<String, String> polja = new LinkedHashMap<>();
        for (FieldError greska : e.getBindingResult().getFieldErrors()) {
            polja.putIfAbsent(greska.getField(), greska.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(GreskaDto.sPoljima(400, "Bad Request", "Neispravni podaci u zahtjevu",
                        zahtjev.getRequestURI(), polja));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<GreskaDto> prevelikaDatoteka(MaxUploadSizeExceededException e, HttpServletRequest zahtjev) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(GreskaDto.od(413, "Content Too Large",
                        "Fotografija je prevelika (najviše 10 MB)", zahtjev.getRequestURI()));
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<GreskaDto> autorizacija(AuthorizationDeniedException e, HttpServletRequest zahtjev) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(GreskaDto.od(403, "Forbidden",
                        "Nemate ovlasti za ovu radnju", zahtjev.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GreskaDto> neocekivana(Exception e, HttpServletRequest zahtjev) {
        if (e instanceof ErrorResponse odgovorSGreskom) {
            HttpStatusCode status = odgovorSGreskom.getStatusCode();
            String detalj = odgovorSGreskom.getBody().getDetail();
            return ResponseEntity.status(status)
                    .body(GreskaDto.od(status.value(), nazivStatusa(status),
                            detalj != null ? detalj : nazivStatusa(status), zahtjev.getRequestURI()));
        }
        log.error("Neočekivana greška na {} {}", zahtjev.getMethod(), zahtjev.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(GreskaDto.od(500, "Internal Server Error",
                        "Dogodila se neočekivana greška", zahtjev.getRequestURI()));
    }

    private static String nazivStatusa(HttpStatusCode status) {
        HttpStatus poznati = HttpStatus.resolve(status.value());
        return poznati != null ? poznati.getReasonPhrase() : "Error";
    }
}