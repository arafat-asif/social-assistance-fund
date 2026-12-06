package ke.go.socialassistance.repository;

import ke.go.socialassistance.domain.ApplicationStatus;
import ke.go.socialassistance.domain.SocialApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SocialApplicationRepository extends JpaRepository<SocialApplication, Integer>, JpaSpecificationExecutor<SocialApplication> {
    boolean existsByIdNumber(String idNumber);
}
