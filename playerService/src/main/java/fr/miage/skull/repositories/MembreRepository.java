package fr.miage.skull.repositories;

import fr.miage.skull.Entities.MembreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;


import java.util.Optional;

@Repository
public interface MembreRepository extends JpaRepository<MembreEntity,Long> {
    boolean existsByPseudo(String pseudo);
    Optional<MembreEntity> findByPseudo(String pseudo);

    // Tous les membres, du plus de points au moins de points (diagramme : trouverTousLesMembresTriesParPoints)
    List<MembreEntity> findAllByOrderByPointsDesc();

    boolean existsByEmail(String email);
    Optional<MembreEntity> findByEmail(String email);
}
