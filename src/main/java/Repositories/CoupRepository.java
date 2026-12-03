package Repositories;

import Entities.CoupEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CoupRepository extends JpaRepository<CoupEntity,Integer> {
}
