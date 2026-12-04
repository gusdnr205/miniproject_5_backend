package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.Member;
import com.aivle.bookapp.repository.MemberRepository;
import com.aivle.bookapp.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MemberController {
    private final MemberService memberService;

    @GetMapping("/members")
    public List<Member> getAll() {
        return memberService.findAll();
    }

    @GetMapping("/members/{id}")
    public Member getMember(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @GetMapping("/members/email")
    public Member getByEmail(@RequestParam String value) {
        return memberService.findByEmail(value);
    }

    @GetMapping("/members/count")
    public long getCount() {
        return memberService.count();
    }

    @DeleteMapping("/members/{id}")
    public ResponseEntity<Void> deleteMember(@PathVariable Long id) {
        memberService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/members/search")
    public List<Member> search(@RequestParam String keyword) {
        return memberService.search(keyword);
    }

    @GetMapping("/members/find")
    public List<Member> find(@RequestParam String name, @RequestParam String email) {
        return memberService.find(name, email);
    }

    @GetMapping("/members/page")
    public Page<Member> getPage(@RequestParam int page, @RequestParam int size, @RequestParam String sortBy) {
        return memberService.getPage(page, size, sortBy);
    }

    @GetMapping("/members/domain")
    public List<Member> byDomain(@RequestParam String domain) {
        return memberService.byDomain(domain);
    }

    @PostMapping("/members")
    public ResponseEntity<Member> createMember(@Valid @RequestBody Member member) {
        Member saved =  memberService.create(member);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PatchMapping("/members/{id}")
    public Member updateMember(@PathVariable Long id, @RequestBody Member member) {
        return memberService.update(id, member);
    }
}
