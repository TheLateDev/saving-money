package com.example.savingmoney.repository;

import com.example.savingmoney.model.SavingsEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SavingsRepository extends JpaRepository<SavingsEntry, Long> {

    @Query("SELECT COALESCE(SUM(s.amount), 0) FROM SavingsEntry s")
    Long getTotalSavings();

    List<SavingsEntry> findAllByOrderBySavedDateDescCreatedAtDescIdDesc();

    List<SavingsEntry> findBySavedDateBetweenOrderBySavedDateDescCreatedAtDescIdDesc(LocalDate from, LocalDate to);
}
