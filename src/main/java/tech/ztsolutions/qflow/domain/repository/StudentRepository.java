package tech.ztsolutions.qflow.domain.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Student;

public interface StudentRepository extends JpaRepository<Student, UUID> {

	Page<Student> findAllByCreatedByUserId(UUID tutorId, Pageable pageable);
}
