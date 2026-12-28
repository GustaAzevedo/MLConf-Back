package com.mlconf.adapters.out.persistence;

import com.mlconf.adapters.out.persistence.jpa.TeamMemberJpaEntity;
import com.mlconf.adapters.out.persistence.jpa.TeamMemberJpaRepository;
import com.mlconf.core.domain.team.Role;
import com.mlconf.core.domain.team.TeamMember;
import com.mlconf.core.domain.team.TeamRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TeamRepositoryAdapter implements TeamRepository {

    private final TeamMemberJpaRepository repository;

    public TeamRepositoryAdapter(TeamMemberJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<TeamMember> findById(UUID id) {
        return repository.findById(id).map(TeamRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<TeamMember> findByUsername(String username) {
        return repository.findByUsername(username).map(TeamRepositoryAdapter::toDomain);
    }

    @Override
    public List<TeamMember> findActive() {
        return repository.findAllByActiveTrueOrderByCreatedAt().stream().map(TeamRepositoryAdapter::toDomain).toList();
    }

    @Override
    public boolean isEmpty() {
        return repository.count() == 0;
    }

    @Override
    public void save(TeamMember member) {
        repository.save(new TeamMemberJpaEntity(member.id(), member.username(), member.passwordHash(),
                member.role().name(), member.active(), member.createdAt()));
    }

    private static TeamMember toDomain(TeamMemberJpaEntity entity) {
        return new TeamMember(entity.getId(), entity.getUsername(), entity.getPasswordHash(),
                Role.valueOf(entity.getRole()), entity.isActive(), entity.getCreatedAt());
    }
}
