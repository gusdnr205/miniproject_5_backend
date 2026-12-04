package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Member;
import com.aivle.bookapp.exception.DuplicateEmailException;
import com.aivle.bookapp.exception.MemberNotFoundException;
import com.aivle.bookapp.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;

    public List<Member> findAll() {
       return memberRepository.findAll();
    }

    public Member findById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new MemberNotFoundException(id));
    }

    public Member findByEmail(String email) {
        return memberRepository.findByEmail(email)
                .orElseThrow(() -> new MemberNotFoundException(email));
    }

    public long count() {
        return memberRepository.count();
    }

    public void delete(Long id) {
        if (!memberRepository.existsById(id)) {
            throw new MemberNotFoundException(id);
        }
        memberRepository.deleteById(id);
    }

    public List<Member> search(String keyword) {
        return memberRepository.findByNameContaining(keyword);
    }

    public List<Member> find(String name, String email) {
        return memberRepository.findByNameAndEmail(name, email);
    }

    public Page<Member> getPage(int page, int size, String sortBy) {
        Sort sort = Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return memberRepository.findAll(pageable);
    }

    public List<Member> byDomain(String domain) {
        return memberRepository.findByEmailEndingWith(domain);
    }

    public Member create(Member member) {
        if (memberRepository.existsByEmail(member.getEmail())) {
            throw new DuplicateEmailException(member.getEmail());
        }
        return memberRepository.save(member);
    }

    public Member update(Long id, Member member) {
        Member existing = findById(id);

        if (member.getName() != null) {
            existing.setName(member.getName());
        }
        if (member.getEmail() != null) {
            existing.setEmail(member.getEmail());
        }

        return memberRepository.save(existing);
    }
}
