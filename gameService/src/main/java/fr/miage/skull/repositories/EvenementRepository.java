package fr.miage.skull.repositories;

import fr.miage.skull.Entities.EvenementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvenementRepository extends JpaRepository<EvenementEntity,Integer> {

    Optional<EvenementEntity> findByMembreEntity(String membreEntity);
}
