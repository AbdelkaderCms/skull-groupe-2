package skull.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import skull.Entities.IAEntity;

@Repository
public interface IARepository extends JpaRepository<IAEntity,Long> {
}
