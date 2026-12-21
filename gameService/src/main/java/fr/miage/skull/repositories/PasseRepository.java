package skull.Repositories;

import skull.Entities.PasseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PasseRepository extends JpaRepository<PasseEntity,Integer> {
}
