package fr.miage.skull.repositories;

import fr.miage.skull.Entities.PoseTuileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PoseTuileRepository extends JpaRepository<PoseTuileEntity,Integer> {
}
