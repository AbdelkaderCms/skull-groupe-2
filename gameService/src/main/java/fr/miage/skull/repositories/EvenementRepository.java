package skull.Repositories;

import skull.Entities.EvenementEntity;
import skull.Entities.MembreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvenementRepository extends JpaRepository<EvenementEntity,Integer> {

    Optional<EvenementEntity> findByMembreEntity(MembreEntity membreEntity);
}
