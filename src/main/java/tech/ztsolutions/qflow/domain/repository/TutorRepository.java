package tech.ztsolutions.qflow.domain.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Tutor;

public interface TutorRepository extends JpaRepository<Tutor, UUID> {
}
