package skull.Repositories;

import skull.Entities.TuileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TuileRepository extends JpaRepository<TuileEntity,Integer> {
    TuileEntity getTuileEntitiesById(Integer id);
}
