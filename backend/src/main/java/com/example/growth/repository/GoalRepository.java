package com.example.growth.repository;

import com.example.growth.entity.Goal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface GoalRepository extends JpaRepository<Goal, Long> {

    @Query("select g.id from Goal g where g.dimensionId = :dimensionId")
    List<Long> findIdsByDimensionId(@Param("dimensionId") Long dimensionId);

    @Query("select g.id from Goal g where g.dimensionId in :dimensionIds")
    List<Long> findIdsByDimensionIdIn(@Param("dimensionIds") Collection<Long> dimensionIds);

    List<Goal> findByDimensionIdOrderByIdDesc(Long dimensionId);

    List<Goal> findByDimensionIdInOrderByDimensionIdAscIdDesc(Collection<Long> dimensionIds);

    long countByDimensionId(Long dimensionId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Goal g WHERE g.dimensionId = :dimensionId")
    int deleteByDimensionId(@Param("dimensionId") Long dimensionId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Goal g WHERE g.dimensionId IN :dimensionIds")
    int deleteByDimensionIdIn(@Param("dimensionIds") Collection<Long> dimensionIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM goal WHERE dimension_id NOT IN (SELECT id FROM dimension)", nativeQuery = true)
    int deleteOrphans();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM goal", nativeQuery = true)
    int deleteAllBulk();
}
