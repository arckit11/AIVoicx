package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.UserMemoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for managing persistent user-level memory.
 */
@Repository
public interface UserMemoryRepository extends JpaRepository<UserMemoryEntity, String> {
}
