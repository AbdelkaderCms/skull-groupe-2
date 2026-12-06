package Repositories;

import Entities.MembreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MembreRepository extends JpaRepository<MembreEntity,Long> {
    boolean existsByPseudo(String pseudo);
    MembreEntity findByPseudo(String pseudo);
    boolean existsByEmail(String email);
    Optional<MembreEntity> findByEmail(String email);
}