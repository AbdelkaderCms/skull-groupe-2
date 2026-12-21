package fr.miage.skull.repositories;

import fr.miage.skull.Entities.CoupEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CoupRepository extends JpaRepository<CoupEntity,Integer> {
}
