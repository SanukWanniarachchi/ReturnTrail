package lk.nsbm.lostfound.reports.repository;

import lk.nsbm.lostfound.reports.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByStudentId(String studentId);

    Optional<User> findByStudentEmail(String studentEmail);

    boolean existsByStudentId(String studentId);

    boolean existsByStudentEmail(String studentEmail);
}
