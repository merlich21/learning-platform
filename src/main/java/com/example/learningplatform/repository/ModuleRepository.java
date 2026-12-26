package com.example.learningplatform.repository;

import com.example.learningplatform.entity.Module;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface ModuleRepository extends JpaRepository<Module, Long> {
    boolean existsByCourseIdAndOrderIndex(Long courseId, int orderIndex);

    List<Module> findByCourseIdOrderByOrderIndex(Long courseId);
}
