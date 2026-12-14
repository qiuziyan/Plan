package com.example.growth.repository;

import com.example.growth.entity.Dimension;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DimensionRepository extends JpaRepository<Dimension, Long> {

    List<Dimension> findByOwnerIdOrderBySortOrderAscIdAsc(Long ownerId);

    Optional<Dimension> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByNameIgnoreCaseAndOwnerId(String name, Long ownerId);

    boolean existsByNameIgnoreCaseAndOwnerIdAndIdNot(String name, Long ownerId, Long id);

    boolean existsByOwnerIdIsNull();

    @Query("select coalesce(max(d.sortOrder), -1) from Dimension d where d.ownerId = :ownerId")
    Integer findMaxSortOrder(@Param("ownerId") Long ownerId);

    @Query("select d.id from Dimension d where d.ownerId = :ownerId")
    List<Long> findIdsByOwnerId(@Param("ownerId") Long ownerId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Dimension d WHERE d.id IN :ids")
    int deleteByIdIn(@Param("ids") List<Long> ids);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM dimension", nativeQuery = true)
    int deleteAllBulk();
}
