package fr.miage.skull.repositories;

import fr.miage.skull.Entities.SetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SetRepository extends JpaRepository<SetEntity,Integer> {
    SetEntity getByPrix(Integer prix);
}
