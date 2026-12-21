package com.leo.admin.repository;

import com.leo.admin.entity.CsItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CsItemRepository extends JpaRepository<CsItem, Integer>, JpaSpecificationExecutor<CsItem> {
}
