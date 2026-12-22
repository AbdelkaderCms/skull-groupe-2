package fr.miage.skull.repositories;

import fr.miage.skull.Entities.EnchereEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EnchereRepository extends JpaRepository<EnchereEntity,Integer> {
}
