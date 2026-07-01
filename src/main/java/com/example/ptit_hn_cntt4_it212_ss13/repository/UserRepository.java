package com.example.ptit_hn_cntt4_it212_ss13.repository;

import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends ListCrudRepository<User, Long> {
    Optional<User> findByUsername(String username);
}
