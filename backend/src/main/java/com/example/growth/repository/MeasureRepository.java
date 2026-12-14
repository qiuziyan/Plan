package com.example.growth.repository;

import com.example.growth.entity.Measure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface MeasureRepository extends JpaRepository<Measure, Long> {

    List<Measure> findByGoalIdIn(Collection<Long> goalIds);

    List<Measure> findByGoalIdOrderBySortOrderAscIdAsc(Long goalId);

    @Query("select coalesce(max(m.sortOrder), -1) from Measure m where m.goalId = :goalId")
    Integer findMaxSortOrder(@Param("goalId") Long goalId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Measure m WHERE m.goalId IN :goalIds")
    int deleteByGoalIdIn(@Param("goalIds") Collection<Long> goalIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Measure m WHERE m.goalId = :goalId")
    int deleteByGoalId(@Param("goalId") Long goalId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM measure WHERE goal_id NOT IN (SELECT id FROM goal)", nativeQuery = true)
    int deleteOrphans();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM measure", nativeQuery = true)
    int deleteAllBulk();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Measure m SET m.sortOrder = :sortOrder WHERE m.id = :id AND m.goalId = :goalId")
    int updateSortOrder(@Param("id") Long id, @Param("goalId") Long goalId, @Param("sortOrder") Integer sortOrder);
}
