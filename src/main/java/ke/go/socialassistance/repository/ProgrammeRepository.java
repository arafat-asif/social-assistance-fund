package ke.go.socialassistance.repository;

import ke.go.socialassistance.domain.Programme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProgrammeRepository extends JpaRepository<Programme, Integer> {
    List<Programme> findAllByIdInAndActiveTrue(Collection<Integer> ids);
}
