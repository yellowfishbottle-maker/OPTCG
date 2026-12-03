package com.example.optcgtracker;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TournamentListRepository extends JpaRepository<TournamentList, Long> {

    List<TournamentList> findAllByOrderByDateDescCreatedAtDesc();
}
