package com.anbu.elder;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ElderMemberRepository extends JpaRepository<ElderMember, ElderMember.Key> {}
