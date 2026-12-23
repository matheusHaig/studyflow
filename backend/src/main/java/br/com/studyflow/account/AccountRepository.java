package br.com.studyflow.account;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

interface AccountRepository extends Repository<Account, Long> {
    Optional<Account> findByEmail(String email);

    @Transactional
    @Query(value = """
            INSERT INTO app_user (email, password_hash) VALUES (:email, :hash)
            ON CONFLICT ON CONSTRAINT app_user_email_unique DO NOTHING
            RETURNING id
            """, nativeQuery = true)
    Optional<Long> insert(String email, String hash);
}
