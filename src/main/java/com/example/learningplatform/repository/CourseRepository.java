package com.example.learningplatform.repository;

import com.example.learningplatform.entity.Course;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByCategoryId(Long categoryId);

    List<Course> findByTeacherId(Long teacherId);

    @Query("select distinct c from Course c left join fetch c.modules where c.id = :id")
    Optional<Course> findWithModules(@Param("id") Long id);

    @EntityGraph(attributePaths = {"modules"})
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findGraphById(@Param("id") Long id);
}
