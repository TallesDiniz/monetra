package com.financas.goal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoalItemRepository extends JpaRepository<GoalItem, Long> {

    List<GoalItem> findAllByGoalIdOrderByDisplayOrderAscIdAsc(Long goalId);

    List<GoalItem> findAllByGoalIdInOrderByDisplayOrderAscIdAsc(Collection<Long> goalIds);

    Optional<GoalItem> findByIdAndGoalId(Long id, Long goalId);

    void deleteAllByGoalId(Long goalId);
}
