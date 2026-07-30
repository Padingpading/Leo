package com.leo.admin.repository;

import com.leo.admin.entity.CodeStandard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CodeStandardRepository
        extends JpaRepository<CodeStandard, Integer>, JpaSpecificationExecutor<CodeStandard> {
}
