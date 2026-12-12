package skull.Repositories;

import skull.Entities.RevelationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RevelationRepository extends JpaRepository<RevelationEntity,Integer> {
}
