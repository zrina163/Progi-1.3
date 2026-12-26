package hr.fer.progi.ecosentry.akcija;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface AkcijaCiscenjaRepository extends JpaRepository<AkcijaCiscenja, Integer> {
    boolean existsByUdrugaIdUdrugaAndStatusIn(Integer idUdruga, Collection<StatusAkcije> statusi);
}