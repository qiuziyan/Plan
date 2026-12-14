package com.example.growth.repository;

import com.example.growth.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByGoalIdIn(Collection<Long> goalIds);

    @Query("""
            select r from Review r
            where r.goalId = :goalId
            order by case when r.reviewDate is null then 0 else 1 end,
                     r.reviewDate desc,
                     r.id desc
            """)
    List<Review> findByGoalIdForDisplay(@Param("goalId") Long goalId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Review r WHERE r.goalId IN :goalIds")
    int deleteByGoalIdIn(@Param("goalIds") Collection<Long> goalIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Review r WHERE r.goalId = :goalId")
    int deleteByGoalId(@Param("goalId") Long goalId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM review WHERE goal_id NOT IN (SELECT id FROM goal)", nativeQuery = true)
    int deleteOrphans();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM review", nativeQuery = true)
    int deleteAllBulk();
}
