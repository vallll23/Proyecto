package cl.duoc.psicoevalua.identity.repository;

import cl.duoc.psicoevalua.identity.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.psicoevalua.identity.domain.UserRole;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    List<UserAccount> findAllByRoleOrderByNameAsc(UserRole role);
}
