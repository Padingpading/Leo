package com.leo.admin.repository;

import com.leo.admin.entity.CodeStandardItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CodeStandardItemRepository
        extends JpaRepository<CodeStandardItem, Integer>, JpaSpecificationExecutor<CodeStandardItem> {
}
