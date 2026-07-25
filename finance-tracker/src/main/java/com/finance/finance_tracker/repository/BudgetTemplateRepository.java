package com.finance.finance_tracker.repository;

import com.finance.finance_tracker.model.BudgetTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BudgetTemplateRepository extends JpaRepository<BudgetTemplate, Long> {
	List<BudgetTemplate> findByTemplateName(String templateName);
	void deleteByTemplateName(String templateName);
}
