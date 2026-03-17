package com.smartinvest.repository;

import com.smartinvest.entity.TaskExecutionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务执行日志 Repository
 */
@Repository
public interface TaskExecutionLogRepository extends JpaRepository<TaskExecutionLog, Long> {

    /**
     * 查询指定任务名称的所有日志
     */
    List<TaskExecutionLog> findByTaskNameOrderByStartTimeDesc(String taskName);

    /**
     * 查询指定任务类型的所有日志
     */
    List<TaskExecutionLog> findByTaskTypeOrderByStartTimeDesc(String taskType);

    /**
     * 查询指定状态的所有日志
     */
    List<TaskExecutionLog> findByStatusOrderByStartTimeDesc(String status);

    /**
     * 查询指定时间范围内的日志
     */
    List<TaskExecutionLog> findByStartTimeBetweenOrderByStartTimeDesc(
        LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查询最近的N条日志
     */
    List<TaskExecutionLog> findTop10ByOrderByStartTimeDesc();
}
