package hr.fer.progi.ecosentry.korisnik;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface KorisnikRepository extends JpaRepository<Korisnik, Integer> {

    Optional<Korisnik> findByOidcSub(String oidcSub);

    /*
     * Pretraga za redara. Uzorak uvijek stiže kao "%nesto%" (prazna pretraga je "%%"),
     * pa u upitu nema nijednog null parametra - Hibernate takvima ne zna odrediti tip.
     * coalesce jer ime i email smiju biti null.
     */
    @Query("select k from Korisnik k where lower(coalesce(k.ime, '')) like :uzorak "
            + "or lower(coalesce(k.email, '')) like :uzorak order by k.idKorisnik")
    List<Korisnik> pretrazi(@Param("uzorak") String uzorak);

    @Query("select k from Korisnik k where k.uloga = :uloga and ("
            + "lower(coalesce(k.ime, '')) like :uzorak "
            + "or lower(coalesce(k.email, '')) like :uzorak) order by k.idKorisnik")
    List<Korisnik> pretraziPoUlozi(@Param("uloga") Uloga uloga, @Param("uzorak") String uzorak);
}