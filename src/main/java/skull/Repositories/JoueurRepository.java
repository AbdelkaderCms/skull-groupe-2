package skull.Repositories;

import skull.Entities.JoueurEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JoueurRepository extends JpaRepository<JoueurEntity,Long> {
    public JoueurEntity getJoueurEntitiesByPseudo(String pseudo);

    boolean existsByPseudo(String pseudo);

    Optional<JoueurEntity> findByPseudo(String pseudo);
}
