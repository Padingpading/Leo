package com.leo.admin.repository;

import com.leo.admin.entity.AgentPageConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AgentPageConfigRepository
        extends JpaRepository<AgentPageConfig, Integer>, JpaSpecificationExecutor<AgentPageConfig> {
}
