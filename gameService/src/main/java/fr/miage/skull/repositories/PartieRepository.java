package fr.miage.skull.repositories;

import fr.miage.skull.Entities.PartieEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartieRepository extends JpaRepository<PartieEntity,Long> {

    // Les 5 dernières parties d'un joueur (retrouvé par son pseudo), de la plus récente à la plus ancienne
    List<PartieEntity> findTop5ByJoueurs_PseudoAndGagnantEntityIsNotNullOrderByDateDesc(
            String pseudo
    );
    // Nombre de parties gagnées par un joueur (retrouvé par son pseudo)
    long countByGagnantEntity_Pseudo(String pseudo);
}