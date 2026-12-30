package tech.ztsolutions.qflow.domain.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Student;

public interface StudentRepository extends JpaRepository<Student, UUID> {
}
