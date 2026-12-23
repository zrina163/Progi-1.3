package hr.fer.progi.ecosentry.udruga;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UdrugaRepository extends JpaRepository<Udruga, Integer> {

    Optional<Udruga> findByKorisnikIdKorisnik(Integer idKorisnik);

    boolean existsByKorisnikIdKorisnik(Integer idKorisnik);
    
    @Query("select u from Udruga u join fetch u.korisnik order by u.idUdruga")
    List<Udruga> sveZaRedara();

    @Query("select u from Udruga u join fetch u.korisnik where u.statusOdobrenja = :status order by u.idUdruga")
    List<Udruga> zaRedaraPoStatusu(@Param("status") StatusOdobrenja status);

    @Query("select u from Udruga u join fetch u.korisnik where u.idUdruga = :id")
    Optional<Udruga> nadjiSVoditeljem(@Param("id") Integer id);
}