package sn.edu.isepat.dbe6.tp_api_rest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.edu.isepat.dbe6.tp_api_rest.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}