package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    List<Member> findByNameContaining(String keyword);
    List<Member> findByNameAndEmail(String name, String email);
    List<Member> findByEmailEndingWith(String keyword);
    Optional<Member> findByEmail(String email);
    boolean existsByEmail(String email);
}
